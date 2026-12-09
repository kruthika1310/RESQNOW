/* Real-time alerts for staff pages (WebSocket). Shows a message and, on pages marked
   data-live="1", refreshes the page so new data appears without clicking. */
(function () {
  var body = document.body;
  var token = body.getAttribute('data-ws');
  if (!token || !('WebSocket' in window)) return;
  var live = body.getAttribute('data-live') === '1';
  var scheme = location.protocol === 'https:' ? 'wss://' : 'ws://';
  var url = scheme + location.host + body.getAttribute('data-ctx') + '/ws/alerts?t=' + encodeURIComponent(token);

  function toast(text) {
    var el = document.createElement('div');
    el.className = 'rq-toast';
    el.setAttribute('role', 'status');
    el.textContent = text;
    document.body.appendChild(el);
    setTimeout(function () { el.remove(); }, 4000);
  }

  function connect() {
    var ws = new WebSocket(url);
    ws.onmessage = function (e) {
      try {
        var d = JSON.parse(e.data);
        toast(d.message);
        if (live) setTimeout(function () { location.reload(); }, 1800);
      } catch (x) { /* ignore bad message */ }
    };
    ws.onclose = function (ev) {
      if (ev.code !== 1008) setTimeout(connect, 5000);   // 1008 = not logged in: stop trying
    };
  }
  connect();
})();
