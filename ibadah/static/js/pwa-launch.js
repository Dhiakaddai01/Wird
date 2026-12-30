export function resolvePwaLaunch(href, currentRoute = 'home', allowedRoutes = []) {
  const url = new URL(href);
  const requestedRoute = url.searchParams.get('open') || '';
  const source = url.searchParams.get('source') || '';
  const route = allowedRoutes.includes(requestedRoute) ? requestedRoute : currentRoute;

  url.searchParams.delete('open');
  url.searchParams.delete('source');

  return {
    route,
    source,
    cleanUrl: `${url.pathname}${url.search}${url.hash}`,
  };
}