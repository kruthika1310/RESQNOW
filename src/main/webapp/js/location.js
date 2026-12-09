/* Shared location helper. Uses the browser Geolocation API with the user's permission.
   Never invents a location: if detection fails it reports the reason instead. */
var RQLoc = (function () {
  function detect(callback) {
    if (!('geolocation' in navigator)) { callback({ state: 'unavailable' }); return; }
    callback({ state: 'detecting' });
    navigator.geolocation.getCurrentPosition(
      function (pos) {
        callback({ state: 'found', lat: pos.coords.latitude, lng: pos.coords.longitude,
                   acc: Math.round(pos.coords.accuracy) });
      },
      function (err) { callback({ state: err.code === 1 ? 'denied' : 'failed' }); },
      { enableHighAccuracy: true, timeout: 15000, maximumAge: 30000 }
    );
  }
  /* Plain-language message for each state */
  function message(p) {
    switch (p.state) {
      case 'detecting':   return 'Detecting your location\u2026';
      case 'found':       return 'Location found (accuracy about ' + p.acc + ' m)';
      case 'denied':      return 'Location permission denied. You can mark your location on the map.';
      case 'unavailable': return 'This browser cannot detect location. You can mark it on the map.';
      default:            return 'Could not detect your location. You can still report an emergency.';
    }
  }
  return { detect: detect, message: message };
})();
