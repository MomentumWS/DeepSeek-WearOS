import com.deepseek.chat.watch.CircleGeometry;
import java.util.Arrays;

public class GeometryCheck {
    public static void main(String[] args) {
        int count = 0;
        for (int width = 240; width <= 640; width += 2) {
            for (float density : new float[]{1f, 1.5f, 2f, 2.125f, 2.5f, 3f}) {
                double limit = width / 2.0 - 4 * density;
                for (float[] band : new float[][]{{0.125f * width, 0.30f * width}, {0.52f * width, 0.85f * width}, {0.30f * width, 0.52f * width}}) {
                    float inset = CircleGeometry.horizontalInset(width, width, density, band[0], band[1]) * density;
                    for (float x : new float[]{inset, width - inset}) {
                    for (float y : band) {
                        double distance = Math.hypot(x - width / 2.0, y - width / 2.0);
                        if (distance > limit + 1e-4) throw new AssertionError(width + ":" + Arrays.toString(band));
                    }
                }
                count++;
                }
            }
        }
        System.out.println("PASS: " + count + " screen band cases, 4 corners per case");
        for (float[] band : new float[][]{{59.5f, 144.5f}, {242f, 412f}, {144.5f, 242f}}) {
            float inset = CircleGeometry.horizontalInset(480, 480, 2.125f, band[0], band[1]);
            System.out.println("480x480 @340dpi band=" + Arrays.toString(band) + "; horizontal inset dp=" + inset + "; width px=" + (480 - 2 * inset * 2.125f));
        }
        System.out.println("This checks geometry, not Android UI rendering.");
    }
}
