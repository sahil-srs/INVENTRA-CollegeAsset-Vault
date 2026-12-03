package vault;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Starts the other subject modules (OpenGL 3D lab, assembly COA module, C++ DS console). */
public final class ModuleLauncher {
    private static final boolean WINDOWS = System.getProperty("os.name", "").toLowerCase().contains("win");

    private final File root;
    private final File statusFile;

    public ModuleLauncher(File root, File statusFile) {
        this.root = root;
        this.statusFile = statusFile;
    }

    /** CG: 3D lab. Reads data/lab_status.csv and reloads it automatically when Java changes it. */
    public void open3DLab() throws VaultException {
        File dir = new File(root, "cg");
        File exe = new File(dir, WINDOWS ? "lab3d.exe" : "lab3d");
        require(exe, WINDOWS
                ? "g++ cg/lab3d.cpp -o cg/lab3d.exe -lfreeglut -lopengl32 -lglu32"
                : "g++ cg/lab3d.cpp -o cg/lab3d -lglut -lGLU -lGL");
        start(dir, exe.getAbsolutePath(), statusFile.getAbsolutePath());
    }

    /** COA: assembly program (Linux x86-64). On Windows it runs inside WSL. */
    public void openCoaModule() throws VaultException {
        File dir = new File(root, "coa");
        File exe = new File(dir, "coa_module");
        require(exe, "nasm -f elf64 coa/coa_module.asm -o coa/coa_module.o && ld coa/coa_module.o -o coa/coa_module"
                + (WINDOWS ? "   (run inside WSL)" : ""));
        inTerminal(dir, WINDOWS ? new String[]{"wsl", "./coa_module"} : new String[]{"./coa_module"});
    }

    /** DS: original C++ console program with the same data structures. */
    public void openDsConsole() throws VaultException {
        File dir = new File(root, "ds");
        File exe = new File(dir, WINDOWS ? "ds_module.exe" : "ds_module");
        require(exe, "g++ -std=c++11 ds/ds_module.cpp -o ds/" + exe.getName());
        inTerminal(dir, new String[]{WINDOWS ? "ds_module.exe" : "./ds_module"});
    }

    private static void require(File exe, String buildCommand) throws VaultException {
        if (!exe.exists()) {
            throw new VaultException("Module not built yet: " + exe.getName()
                    + "\n\nBuild it from the project folder with:\n" + buildCommand);
        }
    }

    private static void start(File dir, String... command) throws VaultException {
        try {
            new ProcessBuilder(command).directory(dir).start();
        } catch (IOException e) {
            throw new VaultException("Could not start " + command[0] + ": " + e.getMessage(), e);
        }
    }

    private static void inTerminal(File dir, String[] program) throws VaultException {
        List<String> cmd = new ArrayList<>();

        if (WINDOWS) {
            cmd.add("cmd");
            cmd.add("/c");
            cmd.add("start");
            cmd.add("Module");
            for (String p : program) cmd.add(p);
            start(dir, cmd.toArray(new String[0]));
            return;
        }

        String[][] terminals = {{"x-terminal-emulator", "-e"}, {"gnome-terminal", "--"}, {"konsole", "-e"}, {"xterm", "-e"}};
        for (String[] t : terminals) {
            cmd.clear();
            for (String s : t) cmd.add(s);
            for (String p : program) cmd.add(p);
            try {
                new ProcessBuilder(cmd).directory(dir).start();
                return;
            } catch (IOException ignored) {
                // try the next terminal
            }
        }
        throw new VaultException("No terminal found. Open a terminal in the '" + dir.getName()
                + "' folder and run: " + String.join(" ", program));
    }
}
