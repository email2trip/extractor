package xyz.email2trip.api;

public enum Interest {

    CULTURE_HISTORIC("Culture & Historic"),
    NATURE("Nature"),
    SHOPPING("Shopping"),
    NIGHTLIFE("Nightlife"),
    RELIGIOUS("Religious");

    private final String label;

    Interest(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

}
