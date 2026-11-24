package net.ridez.horror.client;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

// The Heroine statue's shape, sculpted in art/tools/statue_design.py and exported by it (`export`) to
// assets/horrormod/statues/heroine.bin: her head (made apart, to be turned round PIVOT) and the rest of her, in her own
// units (she stands on y = 0, about 14 tall, facing +z), as quads with a smooth normal at each corner. Read once.
final class HeroineStatue {
    private static final String FILE = "/assets/horrormod/statues/heroine.bin";

    // A part of her: each quad as x y z nx ny nz at each of its four corners.
    static final class Mesh {
        final List<double[]> quads = new ArrayList<>();
    }

    private static HeroineStatue loaded;
    final double pivotX, pivotY, pivotZ;
    final Mesh head, body;

    private HeroineStatue(DataInputStream pIn) throws IOException {
        if (pIn.readInt() != 0x48535441 || pIn.readInt() != 1) {                 // ('HSTA', version 1)
            throw new IOException("not a Heroine statue file");
        }
        this.pivotX = pIn.readFloat();
        this.pivotY = pIn.readFloat();
        this.pivotZ = pIn.readFloat();
        this.head = readMesh(pIn);
        this.body = readMesh(pIn);
    }

    static synchronized HeroineStatue get() {
        if (loaded == null) {
            try (InputStream raw = HeroineStatue.class.getResourceAsStream(FILE)) {
                if (raw == null) {
                    throw new IllegalStateException("missing " + FILE);
                }
                loaded = new HeroineStatue(new DataInputStream(new GZIPInputStream(new BufferedInputStream(raw))));
            } catch (IOException e) {
                throw new IllegalStateException("can't read " + FILE, e);
            }
        }
        return loaded;
    }

    // Vertices (16-bit steps across the box round the part, then the normal as three signed bytes), then the quads (four
    // vertex indices each).
    private static Mesh readMesh(DataInputStream pIn) throws IOException {
        int vertices = pIn.readInt(), quads = pIn.readInt();
        float[] lo = {pIn.readFloat(), pIn.readFloat(), pIn.readFloat()};
        float[] hi = {pIn.readFloat(), pIn.readFloat(), pIn.readFloat()};
        double[] v = new double[vertices * 6];
        for (int i = 0; i < vertices; i++) {
            for (int m = 0; m < 3; m++) {
                v[i * 6 + m] = lo[m] + pIn.readUnsignedShort() / 65535.0 * (hi[m] - lo[m]);
            }
            double nx = pIn.readByte(), ny = pIn.readByte(), nz = pIn.readByte();
            double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (len < 1e-9) {
                len = 1;
                ny = 1;
            }
            v[i * 6 + 3] = nx / len;
            v[i * 6 + 4] = ny / len;
            v[i * 6 + 5] = nz / len;
        }
        Mesh mesh = new Mesh();
        for (int q = 0; q < quads; q++) {
            double[] quad = new double[24];
            for (int c = 0; c < 4; c++) {
                System.arraycopy(v, pIn.readInt() * 6, quad, c * 6, 6);
            }
            mesh.quads.add(quad);
        }
        return mesh;
    }
}
