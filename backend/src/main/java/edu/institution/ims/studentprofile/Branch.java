package edu.institution.ims.studentprofile;

public enum Branch {
    COMPUTER_ENGINEERING_A("Computer Engineering - A"),
    COMPUTER_ENGINEERING_B("Computer Engineering - B");

    private final String label;
    Branch(String label) { this.label = label; }
    public String getLabel() { return label; }
}
