package com.qualcomm.ftccommon;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public class SoundPlayer implements android.media.SoundPool.OnLoadCompleteListener, org.firstinspires.ftc.robotcore.internal.android.SoundPoolIntf {
    public static final java.lang.String TAG = "SoundPlayer";
    public static boolean TRACE;
    public static final int msSoundTransmissionFreshness = 400;
    protected final java.lang.Object lock;
    protected final boolean isRobotController;
    protected android.media.SoundPool soundPool;
    protected java.util.concurrent.CountDownLatch currentlyLoadingLatch;
    protected java.util.concurrent.ExecutorService threadPool;
    protected java.util.concurrent.ScheduledExecutorService scheduledThreadPool;
    protected float soundOnVolume;
    protected float soundOffVolume;
    protected float masterVolume;
    protected SoundPlayer(Placeholder none) { lock = null; isRobotController = false; }
    public SoundPlayer(int arg0, int arg1) { throw new NotInSimulatorException("SoundPlayer"); }
    public static com.qualcomm.ftccommon.SoundPlayer getInstance() { throw new NotInSimulatorException("SoundPlayer.getInstance()"); }
    public void close() { throw new NotInSimulatorException("SoundPlayer.close()"); }
    public void prefillSoundCache(int... arg0) { throw new NotInSimulatorException("SoundPlayer.prefillSoundCache()"); }
    public void startPlaying(android.content.Context arg0, int arg1) { throw new NotInSimulatorException("SoundPlayer.startPlaying()"); }
    public void startPlaying(android.content.Context arg0, java.io.File arg1) { throw new NotInSimulatorException("SoundPlayer.startPlaying()"); }
    public void startPlaying(android.content.Context arg0, int arg1, com.qualcomm.ftccommon.SoundPlayer.PlaySoundParams arg2, org.firstinspires.ftc.robotcore.external.function.Consumer<java.lang.Integer> arg3, java.lang.Runnable arg4) { throw new NotInSimulatorException("SoundPlayer.startPlaying()"); }
    public void startPlaying(android.content.Context arg0, java.io.File arg1, com.qualcomm.ftccommon.SoundPlayer.PlaySoundParams arg2, org.firstinspires.ftc.robotcore.external.function.Consumer<java.lang.Integer> arg3, java.lang.Runnable arg4) { throw new NotInSimulatorException("SoundPlayer.startPlaying()"); }
    public void stopPlayingAll() { throw new NotInSimulatorException("SoundPlayer.stopPlayingAll()"); }
    public void stopPlayingLoops() { throw new NotInSimulatorException("SoundPlayer.stopPlayingLoops()"); }
    public boolean preload(android.content.Context arg0, int arg1) { throw new NotInSimulatorException("SoundPlayer.preload()"); }
    public boolean preload(android.content.Context arg0, java.io.File arg1) { throw new NotInSimulatorException("SoundPlayer.preload()"); }
    public void setMasterVolume(float arg0) { throw new NotInSimulatorException("SoundPlayer.setMasterVolume()"); }
    public float getMasterVolume() { throw new NotInSimulatorException("SoundPlayer.getMasterVolume()"); }
    public void play(android.content.Context arg0, int arg1) { throw new NotInSimulatorException("SoundPlayer.play()"); }
    public void play(android.content.Context arg0, int arg1, boolean arg2) { throw new NotInSimulatorException("SoundPlayer.play()"); }
    protected void loadAndStartPlaying(android.content.Context arg0, int arg1, com.qualcomm.ftccommon.SoundPlayer.PlaySoundParams arg2, org.firstinspires.ftc.robotcore.external.function.Consumer<java.lang.Integer> arg3, java.lang.Runnable arg4) { throw new NotInSimulatorException("SoundPlayer.loadAndStartPlaying()"); }
    protected void loadAndStartPlaying(android.content.Context arg0, java.io.File arg1, com.qualcomm.ftccommon.SoundPlayer.PlaySoundParams arg2, org.firstinspires.ftc.robotcore.external.function.Consumer<java.lang.Integer> arg3, java.lang.Runnable arg4) { throw new NotInSimulatorException("SoundPlayer.loadAndStartPlaying()"); }
    public boolean isLocalSoundOn() { throw new NotInSimulatorException("SoundPlayer.isLocalSoundOn()"); }
    protected int getMsDuration(android.content.Context arg0, int arg1) { throw new NotInSimulatorException("SoundPlayer.getMsDuration()"); }
    protected int getMsDuration(android.content.Context arg0, java.io.File arg1) { throw new NotInSimulatorException("SoundPlayer.getMsDuration()"); }
    protected void waitForLoadCompletion() { throw new NotInSimulatorException("SoundPlayer.waitForLoadCompletion()"); }
    public void onLoadComplete(android.media.SoundPool arg0, int arg1, int arg2) { throw new NotInSimulatorException("SoundPlayer.onLoadComplete()"); }
    protected long getMsNow() { throw new NotInSimulatorException("SoundPlayer.getMsNow()"); }
    protected void ensureCached(android.content.Context arg0, int arg1) { throw new NotInSimulatorException("SoundPlayer.ensureCached()"); }
    protected static void copy(java.io.InputStream arg0, java.io.OutputStream arg1, int arg2) throws java.io.IOException { throw new NotInSimulatorException("SoundPlayer.copy()"); }
    protected void safeClose(java.lang.Object arg0) { throw new NotInSimulatorException("SoundPlayer.safeClose()"); }
    public void play(android.content.Context arg0, int arg1, float arg2, int arg3, float arg4) { throw new NotInSimulatorException("SoundPlayer.play()"); }
    public void play(android.content.Context arg0, java.io.File arg1, float arg2, int arg3, float arg4) { throw new NotInSimulatorException("SoundPlayer.play()"); }
    public static class PlaySoundParams {
        public float volume;
        public boolean waitForNonLoopingSoundsToFinish;
        public int loopControl;
        public float rate;
        protected PlaySoundParams(Placeholder none) { }
        public PlaySoundParams() { throw new NotInSimulatorException("SoundPlayer.PlaySoundParams"); }
        public PlaySoundParams(boolean arg0) { throw new NotInSimulatorException("SoundPlayer.PlaySoundParams"); }
        public PlaySoundParams(com.qualcomm.ftccommon.SoundPlayer.PlaySoundParams arg0) { throw new NotInSimulatorException("SoundPlayer.PlaySoundParams"); }
        public boolean isLooping() { throw new NotInSimulatorException("SoundPlayer.PlaySoundParams.isLooping()"); }
    }
}
