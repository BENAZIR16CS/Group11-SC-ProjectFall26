/** Checks the example form before the screen shows a result. */
public class SmsExampleController {
    public String checkName(SmsExampleDomain form) {
        if (form.getName().isEmpty()) {
            return "Enter a name first.";
        }
        if (!form.getName().matches("[A-Za-z ]+")) {
            return "Use letters and spaces in the name.";
        }
        return null; // No error means the form passed these checks.
    }
}
