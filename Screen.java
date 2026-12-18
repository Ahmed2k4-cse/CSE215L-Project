import javax.swing.JPanel;
import javax.swing.JOptionPane;

public abstract class Screen extends JPanel {
    private String title;
    protected Screen (String title){
        this.title=title;
        
    }
    public String getTitle(){
        return title;
    }
    public abstract void  refresh();//no body because every screen may need to refresh differently.
    protected void showError(String message) {
        JOptionPane.showMessageDialog(//For example, if the user enters an incorrect password, the application can show an error message.
                this,
                message,
                title,
                JOptionPane.ERROR_MESSAGE
        );
    }

    protected void showMessage(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                title,
                JOptionPane.INFORMATION_MESSAGE
        );
    }
    
}
