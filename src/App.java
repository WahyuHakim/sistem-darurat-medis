import javax.swing.SwingUtilities;
import meddrop.ui.CommandCenter;

public class App {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new CommandCenter().setVisible(true));
    }
}
