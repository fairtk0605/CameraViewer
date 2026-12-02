package camctrl.pylon.jna;

public class PylonException extends RuntimeException {
  private final int errorCode;

  public PylonException(String message, int errorCode) {
    super(String.format("%s (ErrorCode: 0x%08X)", message, errorCode));
    this.errorCode = errorCode;
  }

  public int getErrorCode() {
    return errorCode;
  }

  public static void checkError(int errorCode, String message) {
    if (errorCode != 0) {
      throw new PylonException(message, errorCode);
    }
  }
}
