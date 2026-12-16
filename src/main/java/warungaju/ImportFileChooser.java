package warungaju;

import java.awt.Component;
import java.io.File;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;
import javax.swing.JFileChooser;

final class ImportFileChooser {
    private static final Logger LOGGER =
        Logger.getLogger(ImportFileChooser.class.getName());
    private static final String LAST_DIRECTORY_KEY = "lastImportDirectory";
    private static final Preferences PREFERENCES =
        Preferences.userNodeForPackage(ImportFileChooser.class);

    private ImportFileChooser() {
    }

    static JFileChooser create() {
        return new JFileChooser(lastDirectory());
    }

    static int showOpenDialog(Component parent, JFileChooser chooser) {
        int result = chooser.showOpenDialog(parent);
        rememberDirectory(chooser.getCurrentDirectory());
        return result;
    }

    private static File lastDirectory() {
        try {
            String path = PREFERENCES.get(LAST_DIRECTORY_KEY, null);
            if (path == null || path.trim().isEmpty()) return null;
            File directory = new File(path);
            return directory.isDirectory() ? directory : null;
        } catch (SecurityException ex) {
            LOGGER.log(Level.WARNING, "Tidak dapat membaca folder impor terakhir.", ex);
            return null;
        }
    }

    private static void rememberDirectory(File directory) {
        if (directory == null || !directory.isDirectory()) return;
        try {
            PREFERENCES.put(LAST_DIRECTORY_KEY, directory.getAbsolutePath());
            PREFERENCES.flush();
        } catch (SecurityException | BackingStoreException ex) {
            LOGGER.log(Level.WARNING, "Tidak dapat menyimpan folder impor terakhir.", ex);
        }
    }
}
