package camctrl.pylon.jna;

import com.sun.jna.Pointer;
import com.sun.jna.ptr.ByteByReference;
import com.sun.jna.ptr.LongByReference;
import com.sun.jna.ptr.PointerByReference;
import com.sun.jna.win32.StdCallLibrary;

public interface PylonStreamAPI extends StdCallLibrary {
        int PylonDeviceGetStreamGrabber(long hDev, long index, LongByReference hGrabber);

        int PylonStreamGrabberOpen(long hGrabber);

        int PylonStreamGrabberClose(long hGrabber);

        int PylonStreamGrabberGetWaitObject(long hGrabber, LongByReference hWait);

        int PylonStreamGrabberSetMaxNumBuffer(long hGrabber, long numBuffers);

        int PylonStreamGrabberSetMaxBufferSize(long hGrabber, long maxSize);

        int PylonStreamGrabberPrepareGrab(long hGrabber);

        int PylonStreamGrabberFinishGrab(long hGrabber);

        int PylonStreamGrabberRegisterBuffer(long hGrabber, Pointer pBuffer, long bufferSize,
                        PointerByReference phBuf);

        int PylonStreamGrabberDeregisterBuffer(long hGrabber, Pointer hBuf);

        int PylonStreamGrabberQueueBuffer(long hGrabber, Pointer hBuf, Pointer pContext);

        int PylonStreamGrabberRetrieveResult(long hGrabber, PylonGrabResult pGrabResult,
                        ByteByReference pReady);

        int PylonStreamGrabberFlushBuffersToOutput(long hGrabber);

        int PylonWaitObjectWait(long hWait, int timeoutMs, ByteByReference pResult);
}
