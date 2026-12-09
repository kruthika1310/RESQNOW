/* Map + location handling for the emergency form. */
(function () {
  var DEFAULT_CENTER = [12.9716, 77.5946];   // only where the map opens, NOT a fake location
  var map = L.map('map').setView(DEFAULT_CENTER, 11);
  L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19, attribution: '&copy; OpenStreetMap contributors'
  }).addTo(map);

  var marker = null;
  var latEl = document.getElementById('lat');
  var lngEl = document.getElementById('lng');
  var srcEl = document.getElementById('locSource');
  var statusEl = document.getElementById('locStatus');

  function setPoint(lat, lng, source) {
    if (!marker) {
      marker = L.marker([lat, lng], { draggable: true }).addTo(map);
      marker.on('dragend', function () {
        var p = marker.getLatLng();
        setPoint(p.lat, p.lng, 'MANUAL');
      });
    } else {
      marker.setLatLng([lat, lng]);
    }
    latEl.value = lat.toFixed(7);
    lngEl.value = lng.toFixed(7);
    srcEl.value = source;
    statusEl.textContent = (source === 'GPS' ? 'Your detected location' : 'Location you marked')
      + ': ' + lat.toFixed(5) + ', ' + lng.toFixed(5);
  }

  map.on('click', function (e) { setPoint(e.latlng.lat, e.latlng.lng, 'MANUAL'); });

  function detect() {
    RQLoc.detect(function (p) {
      statusEl.textContent = RQLoc.message(p);
      if (p.state === 'found') {
        setPoint(p.lat, p.lng, 'GPS');
        map.setView([p.lat, p.lng], 16);
      }
    });
  }
  document.getElementById('detectBtn').addEventListener('click', detect);

  /* If the server sent the form back with an error, keep the earlier location */
  if (latEl.value && lngEl.value) {
    var lat = parseFloat(latEl.value), lng = parseFloat(lngEl.value);
    if (!isNaN(lat) && !isNaN(lng)) {
      setPoint(lat, lng, srcEl.value === 'GPS' ? 'GPS' : 'MANUAL');
      map.setView([lat, lng], 16);
      return;
    }
  }
  detect();
})();
