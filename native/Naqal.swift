import AppKit
import Carbon
import ScreenCaptureKit
import Vision

// C entry points own their return values. Blocking calls only run on the Java worker.
private func json(_ value: Any) -> UnsafeMutableRawPointer? {
    guard let data = try? JSONSerialization.data(withJSONObject: value),
          let string = String(data: data, encoding: .utf8), let bytes = strdup(string) else { return nil }
    return UnsafeMutableRawPointer(bytes)
}

@_cdecl("naqal_free")
public func releaseBuffer(_ buffer: UnsafeMutableRawPointer?) { free(buffer) }

private final class ResultBox<T> {
    var value: T?
    let ready = DispatchSemaphore(value: 0)
    func finish(_ result: T?) {
        value = result
        ready.signal()
    }
    func get() -> T? {
        guard !Thread.isMainThread, ready.wait(timeout: .now() + 12) == .success else { return nil }
        return value
    }
}

private func available() -> SCShareableContent? {
    let result = ResultBox<SCShareableContent>()
    SCShareableContent.getExcludingDesktopWindows(true, onScreenWindowsOnly: true) { content, _ in
        result.finish(content)
    }
    return result.get()
}

private func allowed(_ window: SCWindow) -> Bool {
    guard let app = window.owningApplication else { return false }
    return app.processID != getpid() && window.windowLayer == 0 && window.isOnScreen
        && window.frame.width > 1 && window.frame.height > 1
}

@_cdecl("naqal_windows")
public func windows() -> UnsafeMutableRawPointer? {
    autoreleasepool {
        guard let content = available() else { return nil }
        return json(content.windows.filter(allowed).compactMap { w -> [String:Any]? in
            guard let app = w.owningApplication else { return nil }
            return ["id": w.windowID, "pid": app.processID, "name": app.applicationName,
                    "title": String((w.title ?? "").prefix(100))]
        })
    }
}

@_cdecl("naqal_displays")
public func displays() -> UnsafeMutableRawPointer? {
    var ids = [CGDirectDisplayID](repeating: 0, count: 32)
    var count: UInt32 = 0
    guard CGGetOnlineDisplayList(32, &ids, &count) == .success else { return nil }
    return json(ids.prefix(Int(count)).map { id -> [String:Any] in
        let b = CGDisplayBounds(id)
        return ["id": id, "x": b.minX, "y": b.minY, "width": b.width, "height": b.height,
                "primary": CGDisplayIsMain(id) != 0, "mirror": CGDisplayIsInMirrorSet(id) != 0,
                "active": CGDisplayIsActive(id) != 0]
    })
}

final class Frame {
    let image: CGImage
    init(_ image: CGImage) { self.image = image }
}

// A positive pid identifies a single window. Otherwise id identifies a display.
@_cdecl("naqal_capture")
public func capture(_ id: UInt32, _ pid: Int32, _ x: Double, _ y: Double,
                    _ width: Double, _ height: Double,
                    _ cancelled: @convention(c) () -> Int32) -> UnsafeMutableRawPointer? {
    autoreleasepool {
        guard let content = available() else { return nil }
        let filter: SCContentFilter
        let config = SCStreamConfiguration()
        config.showsCursor = false
        var size: CGSize
        if pid > 0 {
            guard let window = content.windows.first(where: {
                $0.windowID == id && $0.owningApplication?.processID == pid && allowed($0)
            }) else { return nil }
            filter = SCContentFilter(desktopIndependentWindow: window)
            config.ignoreShadowsSingleWindow = true
            size = window.frame.size
        } else {
            guard let display = content.displays.first(where: { $0.displayID == id }),
                  CGDisplayIsActive(id) != 0 else { return nil }
            // Exclude the whole application, including popups created after enumeration.
            guard let own = content.applications.first(where: { $0.processID == getpid() }) else { return nil }
            filter = SCContentFilter(display: display, excludingApplications: [own], exceptingWindows: [])
            if #available(macOS 14.2, *) { filter.includeMenuBar = false }
            size = display.frame.size
            if width > 0 && height > 0 {
                let rect = CGRect(x: x, y: y, width: width, height: height)
                guard CGRect(origin: .zero, size: size).contains(rect) else { return nil }
                config.sourceRect = rect
                size = rect.size
            }
        }
        let scale = min(CGFloat(filter.pointPixelScale), 4096 / max(size.width, size.height))
        config.width = max(1, Int(size.width * scale))
        config.height = max(1, Int(size.height * scale))
        // Recheck after asynchronous enumeration. Do not start a new snapshot after cancellation.
        guard cancelled() == 0 else { return nil }
        let result = ResultBox<CGImage>()
        SCScreenshotManager.captureImage(contentFilter: filter, configuration: config) { image, _ in
            result.finish(image)
        }
        guard let image = result.get() else { return nil }
        return Unmanaged.passRetained(Frame(image)).toOpaque()
    }
}

@_cdecl("naqal_release")
public func releaseFrame(_ handle: UnsafeMutableRawPointer) {
    Unmanaged<Frame>.fromOpaque(handle).release()
}

@_cdecl("naqal_ocr")
public func recognize(_ handle: UnsafeMutableRawPointer) -> UnsafeMutableRawPointer? {
    autoreleasepool {
        let image = Unmanaged<Frame>.fromOpaque(handle).takeUnretainedValue().image
        var pixels = [UInt8](repeating: 0, count: 128 * 128)
        pixels.withUnsafeMutableBytes { p in
            let ctx = CGContext(data: p.baseAddress, width: 128, height: 128, bitsPerComponent: 8,
                                bytesPerRow: 128, space: CGColorSpaceCreateDeviceGray(), bitmapInfo: 0)
            ctx?.draw(image, in: CGRect(x: 0, y: 0, width: 128, height: 128))
        }
        if Int(pixels.max()!) - Int(pixels.min()!) < 4 { return json(["blank": true]) }
        let request = VNRecognizeTextRequest()
        request.recognitionLevel = .accurate
        request.usesLanguageCorrection = false
        try? VNImageRequestHandler(cgImage: image).perform([request])
        let lines = (request.results ?? []).compactMap { observation -> [String:Any]? in
            guard let best = observation.topCandidates(1).first else { return nil }
            let b = observation.boundingBox
            return ["text": best.string, "confidence": best.confidence,
                    "x": b.minX, "y": 1 - b.maxY, "width": b.width, "height": b.height]
        }
        return json(["lines": lines, "width": image.width, "height": image.height])
    }
}

@_cdecl("naqal_png")
public func png(_ handle: UnsafeMutableRawPointer, _ limit: Int32,
                _ length: UnsafeMutablePointer<Int32>) -> UnsafeMutableRawPointer? {
    autoreleasepool {
        let image = Unmanaged<Frame>.fromOpaque(handle).takeUnretainedValue().image
        let ratio = min(1, Double(limit) / Double(max(image.width, image.height)))
        let w = max(1, Int(Double(image.width) * ratio)), h = max(1, Int(Double(image.height) * ratio))
        guard let ctx = CGContext(data: nil, width: w, height: h, bitsPerComponent: 8, bytesPerRow: 0,
                                  space: CGColorSpaceCreateDeviceRGB(), bitmapInfo: CGImageAlphaInfo.noneSkipLast.rawValue)
        else { return nil }
        ctx.interpolationQuality = .high
        ctx.draw(image, in: CGRect(x: 0, y: 0, width: w, height: h))
        guard let scaled = ctx.makeImage(), let data = NSBitmapImageRep(cgImage: scaled)
                .representation(using: .png, properties: [:]), let bytes = malloc(data.count) else { return nil }
        length.pointee = Int32(data.count)
        data.copyBytes(to: bytes.assumingMemoryBound(to: UInt8.self), count: data.count)
        return bytes
    }
}

// Legacy window-based recorders may honor this hint. ScreenCaptureKit can ignore it.
// Track only windows we changed so restoring the Dock preserves AppKit's own restrictions.
private let restrictedWindows = NSHashTable<NSWindow>.weakObjects()
private var sharingObservers: [NSObjectProtocol] = []

private func restrictSharing(_ window: NSWindow) {
    guard window.sharingType == .readOnly else { return }
    restrictedWindows.add(window)
    window.sharingType = .none
}

@_cdecl("naqal_request_exclusion")
public func requestExclusion(_ enabled: Int32) -> Int32 {
    guard Thread.isMainThread else { return 0 }
    let center = NotificationCenter.default
    if enabled == 0 {
        for observer in sharingObservers { center.removeObserver(observer) }
        sharingObservers.removeAll()
        for window in restrictedWindows.allObjects where window.sharingType == .none {
            window.sharingType = .readOnly
        }
        restrictedWindows.removeAllObjects()
        return 1
    }
    if sharingObservers.isEmpty {
        for name in [NSWindow.didChangeOcclusionStateNotification, NSWindow.didBecomeKeyNotification,
                     NSWindow.didChangeScreenNotification] {
            sharingObservers.append(center.addObserver(forName: name, object: nil, queue: .main) { note in
                if let window = note.object as? NSWindow { restrictSharing(window) }
            })
        }
    }
    for window in NSApp.windows { restrictSharing(window) }
    // Reports that we made the request, never whether a recorder will honor it.
    return 1
}

private var alternateKey: EventHotKeyRef?
private var backslashKey: EventHotKeyRef?
private var heldKeys = Set<UInt32>()
private var handler: EventHandlerRef?
private var callback: (@convention(c) (Int32) -> Void)?
private var observers: [NSObjectProtocol] = []
private var sleepObserver: NSObjectProtocol?

@_cdecl("naqal_shortcut")
public func shortcut(_ code: UInt32, _ action: (@convention(c) (Int32) -> Void)?) -> Int32 {
    guard Thread.isMainThread else { return 0 }
    if let previous = alternateKey { UnregisterEventHotKey(previous); alternateKey = nil }
    heldKeys.remove(1)
    callback = action
    guard action != nil else {
        if let previous = backslashKey { UnregisterEventHotKey(previous); backslashKey = nil }
        heldKeys.removeAll()
        if let old = handler { RemoveEventHandler(old); handler = nil }
        for observer in observers { NotificationCenter.default.removeObserver(observer) }
        observers.removeAll()
        if let observer = sleepObserver { NSWorkspace.shared.notificationCenter.removeObserver(observer) }
        sleepObserver = nil
        return 0
    }
    if handler == nil {
        let events = [kEventHotKeyPressed, kEventHotKeyReleased].map {
            EventTypeSpec(eventClass: OSType(kEventClassKeyboard), eventKind: UInt32($0))
        }
        guard InstallEventHandler(GetApplicationEventTarget(), { _, event, _ in
            var id = EventHotKeyID()
            guard GetEventParameter(event, EventParamName(kEventParamDirectObject),
                EventParamType(typeEventHotKeyID), nil, MemoryLayout<EventHotKeyID>.size, nil, &id) == noErr,
                id.signature == 0x4E51414C else { return OSStatus(eventNotHandledErr) }
            if GetEventKind(event) == UInt32(kEventHotKeyReleased) {
                heldKeys.remove(id.id)
            } else if heldKeys.insert(id.id).inserted {
                callback?(0)
            }
            return noErr
        }, events.count, events, nil, &handler) == noErr else { return 0 }
        sleepObserver = NSWorkspace.shared.notificationCenter.addObserver(
            forName: NSWorkspace.willSleepNotification, object: nil, queue: .main
        ) { _ in heldKeys.removeAll(); callback?(2) }
        observers.append(NotificationCenter.default.addObserver(
            forName: NSApplication.didChangeScreenParametersNotification, object: nil, queue: .main
        ) { _ in callback?(1) })
    }
    // Keep Command-backslash active when the user changes the alternate shortcut.
    let target = GetApplicationEventTarget()
    let flags = UInt32(kEventHotKeyExclusive)
    if backslashKey == nil {
        let id = EventHotKeyID(signature: 0x4E51414C, id: 2)
        if RegisterEventHotKey(UInt32(kVK_ANSI_Backslash), UInt32(cmdKey), id, target,
                               flags, &backslashKey) != noErr { backslashKey = nil }
    }
    let alternateID = EventHotKeyID(signature: 0x4E51414C, id: 1)
    let alternate = RegisterEventHotKey(code, UInt32(cmdKey | shiftKey | optionKey), alternateID,
                                        target, flags, &alternateKey) == noErr
    return (alternate ? 1 : 0) | (backslashKey == nil ? 0 : 2)
}

@_cdecl("naqal_copy")
public func localCopy(_ value: UnsafePointer<CChar>) -> Int32 {
    let board = NSPasteboard.general
    board.prepareForNewContents(with: .currentHostOnly)
    return board.setString(String(cString: value), forType: .string) ? 1 : 0
}
