import AppKit
import ScreenCaptureKit

// Run separately from CI on a Mac with a graphical session. Use a small region
// inside a pair of opaque test windows. Do not save images or window lists.
@main struct WindowSharingSmoke {
    @MainActor static func main() {
        let app = NSApplication.shared
        if CommandLine.arguments.count >= 2, let id = UInt32(CommandLine.arguments[1]) {
            Task { @MainActor in
                await probe(id)
                app.terminate(nil)
            }
            app.run()
            return
        }
        app.setActivationPolicy(.accessory)
        let window = NSWindow(contentRect: NSRect(x: 40, y: 80, width: 400, height: 200),
                              styleMask: [.titled], backing: .buffered, defer: false)
        window.title = "Naqal sharing test"
        window.backgroundColor = .white
        let marker = NSView(frame: NSRect(x: 0, y: 0, width: 200, height: 200))
        marker.wantsLayer = true
        marker.layer?.backgroundColor = NSColor.black.cgColor
        window.contentView?.addSubview(marker)
        let backdrop = NSWindow(contentRect: window.frame, styleMask: [.borderless], backing: .buffered, defer: false)
        backdrop.backgroundColor = .gray
        backdrop.title = "Naqal test backdrop"
        backdrop.level = .floating
        backdrop.orderFrontRegardless()
        window.level = .floating
        window.orderFrontRegardless()
        Task { @MainActor in
            defer { backdrop.orderOut(nil) }
            let original = window.sharingType
            try? await Task.sleep(nanoseconds: 400_000_000)
            if CGPreflightScreenCaptureAccess() {
                print("Baseline")
                sample(window)
            }
            precondition(requestExclusion(1) == 1)
            precondition(window.isVisible && !window.isMiniaturized)
            print("Exclusion requested. AppKit reports sharing type \(window.sharingType.rawValue).")
            let panel = NSPanel(contentRect: NSRect(x: 50, y: 330, width: 210, height: 80),
                                styleMask: [.titled], backing: .buffered, defer: false)
            let panelOriginal = panel.sharingType
            panel.orderFrontRegardless()
            try? await Task.sleep(nanoseconds: 400_000_000)
            print("New panel sharing type \(panel.sharingType.rawValue).")
            panel.orderOut(nil)
            if CGPreflightScreenCaptureAccess() {
                sample(window)
            } else {
                print("Skipped ScreenCaptureKit probe. Runner lacks screen recording permission.")
            }
            precondition(requestExclusion(0) == 1)
            precondition(window.sharingType == original && panel.sharingType == panelOriginal)
            precondition(window.isVisible && !window.isMiniaturized)
            print("Original window settings restored.")
            if CGPreflightScreenCaptureAccess() { sample(window) }
            app.terminate(nil)
        }
        app.run()
    }

    // Sample from a separate process, like a meeting client.
    @MainActor static func sample(_ window: NSWindow) {
        let child = Process()
        child.executableURL = Bundle.main.executableURL
        child.arguments = [String(window.windowNumber)] + Array(CommandLine.arguments.dropFirst())
        fflush(stdout)
        do {
            try child.run()
            child.waitUntilExit()
            precondition(child.terminationStatus == 0)
        } catch { fatalError("Could not launch probe") }
    }

    @MainActor static func probe(_ id: UInt32) async {
        do {
            let content = try await SCShareableContent.excludingDesktopWindows(true, onScreenWindowsOnly: true)
            guard let target = content.windows.first(where: {
                $0.owningApplication?.processID == getppid() && $0.windowID == id && $0.title == "Naqal sharing test"
            }) else {
                print("Test window not offered by this picker.")
                return
            }
            let config = SCStreamConfiguration()
            config.width = 400
            config.height = 220
            config.showsCursor = false
            config.ignoreShadowsSingleWindow = true
            await samplePixels("Window", SCContentFilter(desktopIndependentWindow: target), config)
            if let display = content.displays.first(where: { $0.frame.contains(target.frame) }) {
                config.sourceRect = target.frame.offsetBy(dx: -display.frame.minX, dy: -display.frame.minY)
                await samplePixels("Filtered display", SCContentFilter(display: display, including: [target]), config)
                if CommandLine.arguments.contains("--region") {
                    config.sourceRect = CGRect(x: target.frame.midX - display.frame.minX - 50,
                                               y: target.frame.midY - display.frame.minY - 10,
                                               width: 100, height: 20)
                    config.width = 100
                    config.height = 20
                    await samplePixels("Display crop", SCContentFilter(display: display, excludingWindows: []), config)
                }
            }
        } catch { print("Window enumeration failed.") }
    }

    static func samplePixels(_ mode: String, _ filter: SCContentFilter, _ config: SCStreamConfiguration) async {
        do {
            let image = try await SCScreenshotManager.captureImage(contentFilter: filter, configuration: config)
            let bitmap = NSBitmapImageRep(cgImage: image)
            let left = bitmap.colorAt(x: image.width / 4, y: image.height / 2)?.usingColorSpace(.deviceGray)
            let right = bitmap.colorAt(x: image.width * 3 / 4, y: image.height / 2)?.usingColorSpace(.deviceGray)
            if let left, let right, left.whiteComponent < 0.2, right.whiteComponent > 0.8,
               left.alphaComponent > 0.8, right.alphaComponent > 0.8 {
                print("\(mode) captured the marker.")
            } else {
                print("\(mode) did not reproduce the marker (\(image.width) x \(image.height)).")
            }
        } catch { print("\(mode) capture failed.") }
    }
}
