package lk.stayease;

/** Shared, validated details for people in the hotel domain. */
public abstract class Person {
    private String name;
    private String email;
    private String phone;

    protected Person(String name, String email, String phone) {
        updateContact(name, email, phone);
    }

    public void updateContact(String name, String email, String phone) {
        String validName = requireText(name, "Name");
        String validEmail = requireText(email, "Email");
        String validPhone = requireText(phone, "Phone");
        if (!validEmail.contains("@") || validEmail.startsWith("@") || validEmail.endsWith("@")) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        this.name = validName;
        this.email = validEmail;
        this.phone = validPhone;
    }

    private static String requireText(String value, String label) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(label + " is required.");
        return value.trim();
    }

    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
}
