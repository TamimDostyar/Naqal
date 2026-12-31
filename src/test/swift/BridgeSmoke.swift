import AppKit

// Exercise the exact OCR, blank-frame and scaling paths without screen recording access.
@main struct BridgeSmoke {
    static func main() throws {
        let context = CGContext(data: nil, width: 900, height: 200, bitsPerComponent: 8, bytesPerRow: 0,
                                space: CGColorSpaceCreateDeviceRGB(), bitmapInfo: CGImageAlphaInfo.noneSkipLast.rawValue)!
        context.setFillColor(CGColor.white)
        context.fill(CGRect(x: 0, y: 0, width: 900, height: 200))
        let blank = Unmanaged.passRetained(Frame(context.makeImage()!)).toOpaque()
        defer { releaseFrame(blank) }
        let empty = recognize(blank)!
        defer { releaseBuffer(empty) }
        precondition(String(cString: empty.assumingMemoryBound(to: CChar.self)).contains("blank"))
        NSGraphicsContext.saveGraphicsState()
        NSGraphicsContext.current = NSGraphicsContext(cgContext: context, flipped: false)
        ("What is the capital of France?" as NSString).draw(at: NSPoint(x: 30, y: 75),
             withAttributes: [.font: NSFont.systemFont(ofSize: 46), .foregroundColor: NSColor.black])
        NSGraphicsContext.restoreGraphicsState()
        let image = Unmanaged.passRetained(Frame(context.makeImage()!)).toOpaque()
        defer { releaseFrame(image) }
        let start = Date()
        let result = recognize(image)!
        defer { releaseBuffer(result) }
        let text = String(cString: result.assumingMemoryBound(to: CChar.self))
        precondition(text.contains("France") && text.contains("confidence"))
        print("Synthetic OCR completed in \(Int(Date().timeIntervalSince(start)*1000)) ms")
        var size: Int32 = 0
        let bytes = png(image, 450, &size)!
        defer { releaseBuffer(bytes) }
        let scaled = NSBitmapImageRep(data: Data(bytes: bytes, count: Int(size)))!
        precondition(scaled.pixelsWide == 450 && scaled.pixelsHigh == 100)
    }
}
