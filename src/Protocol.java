import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

// Member 5: ByteBuffer, framing, encoding and decoding.
final class Protocol {
    static final int MAX = 8192;
    static ByteBuffer encode(String message) {
        return ByteBuffer.wrap((message + "\n").getBytes(StandardCharsets.UTF_8));
    }
    static List<String> decode(ByteBuffer buffer) {
        List<String> messages = new ArrayList<>();
        buffer.flip();
        int start = buffer.position();
        while (buffer.hasRemaining()) {
            if (buffer.get() == '\n') {
                int end = buffer.position();
                byte[] bytes = new byte[end - start - 1];
                buffer.position(start);
                buffer.get(bytes);
                buffer.get();
                messages.add(new String(bytes, StandardCharsets.UTF_8));
                start = end;
            }
        }
        buffer.position(start);
        buffer.compact(); // retain incomplete TCP message
        if (!buffer.hasRemaining()) throw new IllegalArgumentException("Message too large");
        return messages;
    }
    static String datagram(ByteBuffer buffer) {
        buffer.flip();
        return StandardCharsets.UTF_8.decode(buffer).toString().trim();
    }
}
