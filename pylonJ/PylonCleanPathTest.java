import com.sun.jna.Native;
import com.sun.jna.NativeLibrary;
import com.sun.jna.win32.StdCallLibrary;
import com.sun.jna.ptr.LongByReference;
import java.util.HashMap;
import java.util.Map;

public class PylonCleanPathTest {
	/**
	 * Pylon Path Example
	 * "C:\\Program Files\\Basler\\pylon 10\\Runtime\\x64"
	 */
	private static final String PYLON_RUNTIME_PATH = "";

	public interface PylonCLibrary extends StdCallLibrary {
		Map<String, Object> OPTIONS = new HashMap<String, Object>() {
			{
				put("open_flags", 0x00000008);
			}
		};

		PylonCLibrary INSTANCE = Native.load("PylonC_v10", PylonCLibrary.class, OPTIONS);

		void PylonInitialize();

		void PylonTerminate();

		int PylonEnumerateDevices(LongByReference numDevices);
	}

	public static void main(String[] args) {
		System.out.println("--- OSパス非依存・コンパイルエラー修正版テスト開始 ---");

		try {
			System.out.println("JNAの検索パスに登録中: " + PYLON_RUNTIME_PATH);

			// JNAに対してPylonC_v10の場所を教えておきます
			NativeLibrary.addSearchPath("PylonC_v10", PYLON_RUNTIME_PATH);

			System.out.println("PylonInitializeを実行します...");
			PylonCLibrary.INSTANCE.PylonInitialize();
			System.out.println("🎉 成功: エラーを回避し、OSのパスを汚さずに初期化に成功しました！");

			// カメラ台数の確認
			LongByReference numDevices = new LongByReference(0);
			int errorCode = PylonCLibrary.INSTANCE.PylonEnumerateDevices(numDevices);

			if (errorCode == 0) {
				System.out.println("認識されたカメラの台数: " + numDevices.getValue() + " 台");
			} else {
				System.err.println("カメラ検出失敗。エラーコード: " + errorCode);
			}

		} catch (Throwable e) {
			System.err.println("\n❌ 初期化または実行に失敗しました。");
			e.printStackTrace();
		} finally {
			try {
				PylonCLibrary.INSTANCE.PylonTerminate();
				System.out.println("Pylon終了処理完了。");
			} catch (Throwable t) {
				// 初期化失敗時はスキップ
			}
		}
	}
}
