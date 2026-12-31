import AppKit

// A separate process so ScreenCaptureKit can isolate this window from the test runner.
let app = NSApplication.shared
app.setActivationPolicy(.accessory)
let display = CommandLine.arguments.contains("--display")
let bounds = display ? NSScreen.screens[0].frame : NSRect(x: 30, y: 140, width: 720, height: 400)
let window = NSWindow(contentRect: bounds, styleMask: display ? [.borderless] : [.titled],
                      backing: .buffered, defer: false)
window.title = "Naqal QA \(ProcessInfo.processInfo.processIdentifier)"
window.backgroundColor = .white
let label = NSTextField(wrappingLabelWithString: CommandLine.arguments[1])
label.frame = NSRect(x: 25, y: 20, width: 670, height: 345)
label.font = NSFont.systemFont(ofSize: 24)
label.textColor = .black
window.contentView!.addSubview(label)
if display {
    window.setFrame(bounds, display: true)
    label.frame = NSRect(x: (bounds.width - 650) / 2, y: bounds.height / 2 - 40, width: 650, height: 80)
    for (text, y) in [("File Edit View History", bounds.height - 100), ("Unread messages", bounds.height / 2)] {
        let noise = NSTextField(labelWithString: text)
        noise.frame = NSRect(x: 20, y: y, width: 220, height: 30)
        noise.textColor = .black
        noise.font = NSFont.systemFont(ofSize: 17)
        window.contentView!.addSubview(noise)
    }
}
window.orderFrontRegardless()
Timer.scheduledTimer(withTimeInterval: 30, repeats: false) { _ in NSApp.terminate(nil) }
app.run()
