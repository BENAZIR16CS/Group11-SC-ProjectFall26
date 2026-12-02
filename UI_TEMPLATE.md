# SMS UI Template

This guide is for the Java files directly inside the `SMS(Screens)` folder. It does not use the `Screens` or `Screen Ruqia` folders.

For this stage, build the screen only. Use labels, text boxes, lists, buttons, and panels. Buttons can show a simple message such as “This will be connected later.” We will add the Controller after the UI is ready.

## Simple screen pattern

1. Set the window title and size with `Theme.setupFrame`.
2. Add a title bar with `Theme.header`.
3. Put the screen's parts in a method such as `buildForm` or `buildPage`.
4. Use `BorderLayout`, `GridLayout`, or `GridBagLayout` to place items.
5. Give every text box a label.
6. Use `Theme.styleText` and `Theme.styleButton` so the screens look alike.
7. Start the program from `Main.java` on Swing's event thread.

Example shape:

```java
public class ExampleScreen extends JFrame {
    public ExampleScreen() {
        Theme.setupFrame(this, "SMS - Example");
        add(Theme.header("Example Screen"), BorderLayout.NORTH);
        add(buildPage(), BorderLayout.CENTER);
        setVisible(true);
    }

    private JPanel buildPage() {
        JPanel page = new JPanel(new BorderLayout());
        page.add(new JLabel("Put this screen's information here."), BorderLayout.CENTER);
        return page;
    }
}
```

## What each root UI file does

- `Registration.java` shows the create-account form.
- `Login.java` shows the login form.
- `StudentDashboard.java` and `CommitteeDashboard.java` list each role's options.
- `DashboardFrame.java` builds the shared dashboard cards.
- `CheckEligibility.java` shows the eligibility information form.
- `Theme.java`, `Sidebar.java`, and `BackButton.java` hold shared screen appearance pieces.
- `Main.java` opens the first screen.

The account, login, and eligibility buttons are placeholders right now. No Controller has been added. `Rules.java` and `UserStore.java` have not been changed.

## Before we finish a screen

- The page title says what the page is for.
- Every field and button has a clear name.
- The screen uses the shared colors and fonts.
- The layout still fits when the window is smaller.
- Any example data is clearly marked as example data.
- The screen only shows information and simple placeholder messages for now.


## Open the five screens

Open PowerShell in this folder and run:

```powershell
javac *.java
java ScreenPreview
```

The preview menu opens Login, Registration, Eligibility, Student Dashboard, and Committee Dashboard in separate windows. The menu stays open so you can choose another screen.
