# RESQNOW test checklist

Run `database/resqnow_schema.sql` first to reset the sample data.

## A. Citizen (no login)
1. Open `/`, allow location. The chip shows "Location found".
2. Press SOS, choose Medical, send. You land on `/track` with a reference ID and "Pending".
3. In MySQL: `SELECT * FROM emergencies ORDER BY id DESC;` shows the new row; `emergency_history` and `notifications` each gain a row.
4. Block location and send another request: it still saves (`location_source = UNKNOWN`).
5. Enter a wrong reference on `/track`: friendly "not found" message.
6. Enter a bad phone number such as `123`: the form returns with an error.

## B. Security
1. Open `/admin/dashboard` while logged out: redirected to `/login`.
2. Log in as a responder, then open `/admin/dashboard`: redirected to `/login`.
3. Wrong password: "Invalid email or password." (same message for unknown email).
4. After Log out, press the browser Back button: staff pages are not shown.

## C. Admin
1. Log in as admin. Dashboard counts match the table.
2. Emergencies: search by text, filter by status and priority.
3. Open an emergency: details, map (when GPS exists), set priority.
4. Assign a responder (best match is listed first). Status becomes Assigned; the responder is Busy.
5. Try to assign a Busy responder (use two browsers): rejected with a message.
6. Responders: add a new responder, edit it, log in as it.
7. Analytics: charts render; average time to arrival is shown.

## D. Responder
1. Log in as the assigned responder. The assignment and notification are visible.
2. Press Accept, On the way, Arrived, Resolved in order. Each step updates the admin view and the citizen tracking page.
3. After Resolved the responder is Available again.

## E. Real-time
1. Keep the admin dashboard open in one browser and submit a citizen request in another.
   A toast appears and the dashboard refreshes within about 2 seconds.
2. Assign a responder: the responder dashboard shows a toast and refreshes.
