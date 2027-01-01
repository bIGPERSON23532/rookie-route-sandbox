package com.qualcomm.robotcore.util;

import ftcsim.NotInSimulatorException;
import ftcsim.Placeholder;

/** Not in the simulator yet. Here so that code naming it compiles. Made by tools/Placeholders.java. */
@Placeholder
public class ReadWriteFile {
    public static final java.lang.String TAG = "ReadWriteFile";
    protected static java.nio.charset.Charset charset;
    protected ReadWriteFile(Placeholder none) { }
    public ReadWriteFile() { throw new NotInSimulatorException("ReadWriteFile"); }
    public static java.lang.String readFileOrThrow(java.io.File arg0) throws java.io.IOException { throw new NotInSimulatorException("ReadWriteFile.readFileOrThrow()"); }
    public static java.lang.String readFile(java.io.File arg0) { throw new NotInSimulatorException("ReadWriteFile.readFile()"); }
    public static byte[] readAssetBytes(java.io.File arg0) { throw new NotInSimulatorException("ReadWriteFile.readAssetBytes()"); }
    public static byte[] readFileBytes(java.io.File arg0) { throw new NotInSimulatorException("ReadWriteFile.readFileBytes()"); }
    public static byte[] readAssetBytesOrThrow(java.io.File arg0) throws java.io.IOException { throw new NotInSimulatorException("ReadWriteFile.readAssetBytesOrThrow()"); }
    public static byte[] readRawResourceBytesOrThrow(int arg0) throws java.io.IOException { throw new NotInSimulatorException("ReadWriteFile.readRawResourceBytesOrThrow()"); }
    public static byte[] readFileBytesOrThrow(java.io.File arg0) throws java.io.IOException { throw new NotInSimulatorException("ReadWriteFile.readFileBytesOrThrow()"); }
    protected static byte[] readBytesOrThrow(int arg0, java.io.InputStream arg1) throws java.io.IOException { throw new NotInSimulatorException("ReadWriteFile.readBytesOrThrow()"); }
    public static void writeFile(java.io.File arg0, java.lang.String arg1) { throw new NotInSimulatorException("ReadWriteFile.writeFile()"); }
    public static void writeFileOrThrow(java.io.File arg0, java.lang.String arg1) throws java.io.IOException { throw new NotInSimulatorException("ReadWriteFile.writeFileOrThrow()"); }
    public static void writeFileOrThrow(java.io.File arg0, java.lang.String arg1, java.lang.String arg2) throws java.io.IOException { throw new NotInSimulatorException("ReadWriteFile.writeFileOrThrow()"); }
    public static void writeFile(java.io.File arg0, java.lang.String arg1, java.lang.String arg2) { throw new NotInSimulatorException("ReadWriteFile.writeFile()"); }
    public static void ensureAllChangesAreCommitted(java.io.File arg0) { throw new NotInSimulatorException("ReadWriteFile.ensureAllChangesAreCommitted()"); }
    public static void ensureChangesAreCommitted(java.io.File arg0) { throw new NotInSimulatorException("ReadWriteFile.ensureChangesAreCommitted()"); }
    public static void updateFileRequiringCommit(java.io.File arg0, java.lang.String arg1) { throw new NotInSimulatorException("ReadWriteFile.updateFileRequiringCommit()"); }
}
