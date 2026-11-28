package net.ridez.horror.client;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

// A statue's shape, sculpted in art/tools/statue_design.py and exported by it (`export`) to
// assets/horrormod/statues/<name>.bin: the Heroine (her head made apart, to be turned round its pivot, and the rest of
// her; she stands on y = 0, about 14 tall, facing +z) and the Guardian's figure (all in the second mesh, standing in
// front of his pylon's face at z = 0), in their own units, as quads with a smooth normal at each corner. Each read once.
final class StatueModel {
    static final String HEROINE = "heroine", GUARDIAN = "guardian";
    private static final java.util.Map<String, StatueModel> LOADED = new java.util.HashMap<>();

    // A part of her: each quad as x y z nx ny nz at each of its four corners.
    static final class Mesh {
        final List<double[]> quads = new ArrayList<>();
    }

    final double pivotX, pivotY, pivotZ;
    final Mesh head, body;

    private StatueModel(DataInputStream pIn) throws IOException {
        if (pIn.readInt() != 0x48535441 || pIn.readInt() != 1) {                 // ('HSTA', version 1)
            throw new IOException("not a statue file");
        }
        this.pivotX = pIn.readFloat();
        this.pivotY = pIn.readFloat();
        this.pivotZ = pIn.readFloat();
        this.head = readMesh(pIn);
        this.body = readMesh(pIn);
    }

    static synchronized StatueModel get(String pName) {
        StatueModel model = LOADED.get(pName);
        if (model == null) {
            String file = "/assets/horrormod/statues/" + pName + ".bin";
            try (InputStream raw = StatueModel.class.getResourceAsStream(file)) {
                if (raw == null) {
                    throw new IllegalStateException("missing " + file);
                }
                model = new StatueModel(new DataInputStream(new GZIPInputStream(new BufferedInputStream(raw))));
            } catch (IOException e) {
                throw new IllegalStateException("can't read " + file, e);
            }
            LOADED.put(pName, model);
        }
        return model;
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
