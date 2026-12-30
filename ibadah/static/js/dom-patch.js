import morphdom from "./vendor/morphdom-esm.js";

function nodeKey(node) {
  if (node.nodeType !== 1) return null;
  if (node.id) return `id:${node.id}`;
  const explicitKey = node.getAttribute("data-dom-key");
  if (explicitKey) return `${node.tagName}:${explicitKey}`;
  const holdType = node.getAttribute("data-hold-type");
  const holdId = node.getAttribute("data-hold-id");
  if (holdType && holdId) return `${node.tagName}:${holdType}:${holdId}`;
  const privateEntry = node.getAttribute("data-private-entry");
  if (privateEntry) return `${node.tagName}:private:${privateEntry}`;
  const shareCard = node.getAttribute("data-share-card");
  if (shareCard) return `${node.tagName}:share:${shareCard}`;
  return null;
}

export function patchInnerHtml(root, html) {
  if (!root?.ownerDocument) return root;
  const document = root.ownerDocument;
  const activeElement = document.activeElement;
  const target = document.createElement(root.tagName.toLowerCase());
  target.innerHTML = html;

  return morphdom(root, target, {
    childrenOnly: true,
    getNodeKey: nodeKey,
    onBeforeElUpdated(fromElement, toElement) {
      if (fromElement === activeElement && ["INPUT", "TEXTAREA", "SELECT"].includes(fromElement.tagName)) return false;
      if (fromElement.tagName === "DETAILS" && toElement.tagName === "DETAILS") {
        toElement.open = fromElement.open;
      }
      return true;
    },
  });
}
