package me.xNotSMP.anfangPlugin.tutorial;

public enum TutorialStep {
    STARTER("steps.starter"),
    CLAIM_PLOT("steps.claim-plot"),
    RETURN_TO_SPAWN("steps.return-spawn"),
    GO_TO_FARM("steps.go-farm"),
    BREAK_AND_SELL("steps.break-and-sell"),
    RETURN_HOME("steps.return-home");

    private final String configPath;

    TutorialStep(String configPath) {
        this.configPath = configPath;
    }

    public String getConfigPath() {
        return configPath;
    }

    public TutorialStep next() {
        int nextOrdinal = ordinal() + 1;
        TutorialStep[] values = values();
        if (nextOrdinal >= values.length) {
            return null;
        }
        return values[nextOrdinal];
    }
}
