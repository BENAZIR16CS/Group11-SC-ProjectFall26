/** Holds values entered on the example screen. */
public class SmsExampleDomain {
    private final String name;

    public SmsExampleDomain(String name) {
        this.name = name == null ? "" : name.trim();
    }

    public String getName() {
        return name;
    }
}
