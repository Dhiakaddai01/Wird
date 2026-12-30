import { GOOGLE_CLIENT_ID } from "./google-drive-config.js";

const DRIVE_API = "https://www.googleapis.com/drive/v3";
const BACKUP_FOLDER = "وِرد - النسخ الاحتياطية";
const DRIVE_SCOPE = "openid email https://www.googleapis.com/auth/drive.file";

let identityServicesPromise;
let tokenClient;
let tokenRequest;
let pendingTokenResult;
let accessToken = "";
let tokenExpiresAt = 0;
let consentGranted = false;
let backupFolderId = "";

function configuredClientId() {
	const clientId = String(GOOGLE_CLIENT_ID || "").trim();
	if (!clientId || !clientId.endsWith(".apps.googleusercontent.com")) {
		throw new Error("ضع OAuth Client ID في static/js/google-drive-config.js أولاً.");
	}
	return clientId;
}

function loadIdentityServices() {
	if (globalThis.google?.accounts?.oauth2) return Promise.resolve();
	if (identityServicesPromise) return identityServicesPromise;

	identityServicesPromise = new Promise((resolve, reject) => {
		const script = document.createElement("script");
		script.src = "https://accounts.google.com/gsi/client";
		script.async = true;
		script.defer = true;
		script.onload = () => globalThis.google?.accounts?.oauth2 ? resolve() : reject(new Error("تعذر تحميل خدمة تسجيل الدخول من Google."));
		script.onerror = () => reject(new Error("تعذر الاتصال بخدمة تسجيل الدخول من Google."));
		document.head.append(script);
	}).catch(error => {
		identityServicesPromise = null;
		throw error;
	});
	return identityServicesPromise;
}

export function prepareGoogleDrive() {
	if (!String(GOOGLE_CLIENT_ID || "").trim()) return;
	loadIdentityServices().then(initializeTokenClient).catch(() => {});
}

function initializeTokenClient() {
	if (tokenClient) return tokenClient;
	tokenClient = globalThis.google.accounts.oauth2.initTokenClient({
		client_id: configuredClientId(),
		scope: DRIVE_SCOPE,
		include_granted_scopes: true,
		callback: response => {
			const pending = pendingTokenResult;
			pendingTokenResult = null;
			if (!pending) return;
			if (response.error || !response.access_token) {
				pending.reject(new Error(response.error_description || response.error || "لم يكتمل تسجيل الدخول إلى Google."));
				return;
			}
			accessToken = response.access_token;
			tokenExpiresAt = Date.now() + (Number(response.expires_in) || 3600) * 1000;
			consentGranted = true;
			pending.resolve(accessToken);
		},
		error_callback: error => {
			const pending = pendingTokenResult;
			pendingTokenResult = null;
			const message = error?.type === "popup_closed"
				? "أُغلقت نافذة تسجيل الدخول قبل إكمالها."
				: error?.type === "popup_failed_to_open"
					? "منع المتصفح نافذة Google. اسمح بالنوافذ المنبثقة لهذا الموقع ثم أعد المحاولة."
					: error?.message || "تعذر فتح نافذة تسجيل الدخول إلى Google.";
			pending?.reject(new Error(message));
		},
	});
	return tokenClient;
}

async function getAccessToken({ selectAccount = false } = {}) {
	configuredClientId();
	if (!selectAccount && accessToken && tokenExpiresAt > Date.now() + 60_000) return accessToken;
	if (tokenRequest) return tokenRequest;

	tokenRequest = (async () => {
		if (!tokenClient) {
			await loadIdentityServices();
			initializeTokenClient();
		}

		return new Promise((resolve, reject) => {
			pendingTokenResult = { resolve, reject };
			try {
				const prompt = selectAccount ? "select_account consent" : consentGranted ? "" : "consent";
				tokenClient.requestAccessToken({ prompt });
			} catch (error) {
				pendingTokenResult = null;
				reject(error);
			}
		});
	})().finally(() => {
		tokenRequest = null;
	});
	return tokenRequest;
}

async function driveRequest(url, options = {}, operation = "طلب Google Drive") {
	const token = await getAccessToken();
	const response = await fetch(url, {
		...options,
		headers: { ...options.headers, Authorization: `Bearer ${token}` },
	});
	if (!response.ok) {
		let message = "تعذر إكمال الطلب.";
		try { message = (await response.json()).error?.message || message; } catch {}
		throw new Error(`${operation} (HTTP ${response.status}): ${message}`);
	}
	return response;
}

async function findBackupFolder() {
	const query = new URLSearchParams({
		q: `name = '${BACKUP_FOLDER}' and mimeType = 'application/vnd.google-apps.folder' and trashed = false`,
		fields: "files(id,name)",
		pageSize: "100",
	});
	const response = await driveRequest(`${DRIVE_API}/files?${query}`, {}, "البحث عن مجلد النسخ");
	const { files = [] } = await response.json();
	return files[0]?.id || "";
}

async function ensureBackupFolder() {
	if (backupFolderId) return backupFolderId;
	backupFolderId = await findBackupFolder();
	if (backupFolderId) return backupFolderId;
	const response = await driveRequest(`${DRIVE_API}/files?fields=id,name`, {
		method: "POST",
		headers: { "Content-Type": "application/json" },
		body: JSON.stringify({ name: BACKUP_FOLDER, mimeType: "application/vnd.google-apps.folder" }),
	}, "إنشاء مجلد النسخ");
	backupFolderId = (await response.json()).id;
	return backupFolderId;
}

export async function connectGoogleDrive({ selectAccount = false, expectedEmail = "" } = {}) {
	configuredClientId();
	await getAccessToken({ selectAccount });
	const response = await fetch("https://www.googleapis.com/oauth2/v3/userinfo", {
		headers: { Authorization: `Bearer ${accessToken}` },
	});
	if (!response.ok) throw new Error(`تم تسجيل الدخول لكن تعذر التحقق من البريد الإلكتروني (HTTP ${response.status}).`);
	const profile = await response.json();
	const email = profile.email || "حساب Google";
	if (expectedEmail && email.toLocaleLowerCase() !== expectedEmail.trim().toLocaleLowerCase()) {
		throw new Error(`الحساب الحالي (${email}) لا يطابق الحساب المرتبط (${expectedEmail}). استخدم «تبديل الحساب» واختر الحساب المطلوب.`);
	}
	return email;
}

export async function createDriveBackup() {
	const exportResponse = await fetch("/api/export.zip", { cache: "no-store" });
	if (!exportResponse.ok) throw new Error(`تعذر تجهيز ملف النسخة من الجهاز (HTTP ${exportResponse.status}).`);
	const archive = await exportResponse.blob();
	const disposition = exportResponse.headers.get("Content-Disposition") || "";
	const filename = disposition.match(/filename="?([^";]+)"?/i)?.[1] || `wird-backup-${new Date().toISOString().slice(0, 10)}.zip`;
	const folderId = await ensureBackupFolder();
	const boundary = `wird-${crypto.randomUUID()}`;
	const metadata = { name: filename, mimeType: "application/zip", parents: [folderId], description: "نسخة احتياطية لبيانات تطبيق وِرد." };
	const body = new Blob([
		`--${boundary}\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n${JSON.stringify(metadata)}\r\n`,
		`--${boundary}\r\nContent-Type: application/zip\r\n\r\n`, archive,
		`\r\n--${boundary}--`,
	], { type: `multipart/related; boundary=${boundary}` });
	const response = await driveRequest("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name,createdTime,size", {
		method: "POST",
		headers: { "Content-Type": `multipart/related; boundary=${boundary}` },
		body,
	}, "رفع النسخة إلى Google Drive");
	return response.json();
}

export async function listDriveBackups() {
	const folderId = await findBackupFolder();
	backupFolderId = folderId;
	if (!folderId) return [];
	const query = new URLSearchParams({
		q: `'${folderId}' in parents and mimeType = 'application/zip' and trashed = false`,
		orderBy: "createdTime desc",
		fields: "files(id,name,createdTime,size)",
		pageSize: "100",
	});
	const response = await driveRequest(`${DRIVE_API}/files?${query}`, {}, "عرض النسخ المحفوظة");
	return (await response.json()).files || [];
}

export async function restoreDriveBackup(fileId) {
	if (!fileId) throw new Error("لم يتم تحديد النسخة المطلوب استعادتها.");
	const archive = await driveRequest(`${DRIVE_API}/files/${encodeURIComponent(fileId)}?alt=media`, {}, "تنزيل النسخة من Google Drive");
	const response = await fetch("/api/import.zip", {
		method: "POST",
		headers: { "Content-Type": "application/zip" },
		body: await archive.blob(),
	});
	const result = await response.json().catch(() => ({}));
	if (!response.ok) throw new Error(`تعذرت استعادة النسخة على هذا الجهاز (HTTP ${response.status}): ${result.error || "خطأ محلي"}`);
	return result;
}

export function disconnectGoogleDrive() {
	if (accessToken) {
		fetch("https://oauth2.googleapis.com/revoke", {
			method: "POST",
			headers: { "Content-Type": "application/x-www-form-urlencoded" },
			body: new URLSearchParams({ token: accessToken }),
		}).catch(() => {});
	}
	accessToken = "";
	tokenExpiresAt = 0;
	consentGranted = false;
	backupFolderId = "";
}
