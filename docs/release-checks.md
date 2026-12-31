# macOS release checks

Use synthetic content and a second participant or device. Record OS, client version, selected source, result, and any unexpected frames. Never certify a recorder based on the presenter's preview.

Run `bash scripts/test-window-sharing.sh` on a Mac with screen recording access to compare a practice marker before, during and after the exclusion request. Add `--region` to sample a 100 × 20 point area of the display beneath the marker as well. Keep other windows away during that check. A separate process checks the pixels in memory. The probe reports observations and does not certify a meeting app.

| Check | Pass condition |
|---|---|
| Show in Dock off, then on | The local window stays usable and keeps the draft. Check the receiving feed in each client for window, tab and full-display sharing, including popups, restoring after hide and switching focus. Record any exposure even if the local probe passed. |
| Zoom and Teams desktop sharing, Google Meet full screen | Enter hidden mode before sharing. No Naqal window, answer, tooltip or picker appears in the receiving feed while hidden. Check late model responses and wake. |
| Individual window in each client and browser tab where available | Confirm the intended source at the receiver. Switch tabs and windows. Check for incidental overlays and cursor visibility. |
| Extended desktop | Pin on the unshared display. Drag and expand. Disconnect, sleep, then reconnect. The app stays hidden after losing the selected display. Inspect the transition frame by frame. |
| Mirroring | Mirrored targets cannot be selected. Turning on mirroring while pinned hides Naqal. |
| Global hide and restore | With a draft open, press Command + backslash, switch apps, then press it again. Check that all windows hide, the draft and answer return, and holding the keys triggers only one toggle. Repeat with the Dock switch off. |
| Shortcut collision | Reserve each shortcut in turn. Check that the other shortcut still works and Settings reports the conflict. If both are taken, hiding must stay disabled. |
| Answer screen | Use distinct questions on each display, including negative coordinates and mixed scale factors. One click reads the display containing most of Naqal, skips Naqal itself and opens no picker. Check cancellation and disconnection. |
| Permission denied or revoked | Verify actionable errors and continued typed requests. Repeat after rebuilding the app. |
| Focus and input | Alternate between a disposable editor and Naqal. Verify activation, selection, drag, right-click, IME composition, arrows, Enter, Shift+Enter, Escape and quick switching. |
| Reliability | Repeat 50 capture, cancel, hide and restore cycles. No previous request updates a later one. Check process memory after settling. |
| Server recovery | Stop and restart a test router. Check timeout, authentication failure, incomplete output, cancellation during streaming and a successful retry. |
| Performance | Record text first token and total time, selected-window capture, OCR, vision, and peak memory for separate cold and warm runs on each supported model. |

Use hidden mode before sharing sensitive content. Separate-monitor mode depends on the presenter choosing the correct display. OS prompts, cursors, mirrored pixels and cameras are outside Naqal's control.
