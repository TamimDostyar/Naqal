package overlay.platform;

import com.sun.jna.Function;
import com.sun.jna.NativeLibrary;
import com.sun.jna.Pointer;
import java.nio.charset.StandardCharsets;

/** Read a problem panel locally using Apple's Vision framework on the request worker. */
public final class MacTextRecognition {
    private static final NativeLibrary VISION = NativeLibrary.getInstance(
            "/System/Library/Frameworks/Vision.framework/Vision");
    private static final NativeLibrary OBJC = NativeLibrary.getInstance("objc");
    private static final Function SEND = OBJC.getFunction("objc_msgSend");

    private static Pointer type(String name) {
        return OBJC.getFunction("objc_getClass").invokePointer(new Object[]{name});
    }

    private static Object[] message(Pointer receiver, String selector, Object... args) {
        Object[] values = new Object[args.length + 2];
        values[0] = receiver;
        values[1] = OBJC.getFunction("sel_registerName").invokePointer(new Object[]{selector});
        System.arraycopy(args, 0, values, 2, args.length);
        return values;
    }

    private static Pointer send(Pointer receiver, String selector, Object... args) {
        return SEND.invokePointer(message(receiver, selector, args));
    }

    public static String read(byte[] png) {
        Pointer pool = send(type("NSAutoreleasePool"), "new");
        try {
            Pointer data = send(type("NSData"), "dataWithBytes:length:", png, (long) png.length);
            Pointer handler = send(send(type("VNImageRequestHandler"), "alloc"),
                    "initWithData:options:", data, send(type("NSDictionary"), "dictionary"));
            if (handler == null) return "";
            send(handler, "autorelease");
            Pointer request = send(type("VNRecognizeTextRequest"), "new");
            if (request == null) return "";
            send(request, "autorelease");
            Pointer requests = send(type("NSArray"), "arrayWithObject:", request);
            byte succeeded = (Byte) SEND.invoke(Byte.TYPE,
                    message(handler, "performRequests:error:", requests, null));
            if (succeeded == 0) return "";
            Pointer lines = send(request, "results");
            long count = SEND.invokeLong(message(lines, "count"));
            StringBuilder text = new StringBuilder();
            for (long i = 0; i < count; i++) {
                Pointer line = send(lines, "objectAtIndex:", i);
                Pointer best = send(send(line, "topCandidates:", 1L), "firstObject");
                Pointer bytes = send(send(best, "string"), "UTF8String");
                if (bytes != null) text.append(bytes.getString(0, StandardCharsets.UTF_8.name())).append('\n');
            }
            return text.toString().strip();
        } finally {
            SEND.invokeVoid(message(pool, "drain"));
        }
    }
}
