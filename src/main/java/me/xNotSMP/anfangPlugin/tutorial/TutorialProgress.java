package me.xNotSMP.anfangPlugin.tutorial;

public final class TutorialProgress {
    private TutorialState state;
    private TutorialStep step;
    private boolean minedFarmBlock;

    public TutorialProgress(TutorialState state, TutorialStep step, boolean minedFarmBlock) {
        this.state = state;
        this.step = step;
        this.minedFarmBlock = minedFarmBlock;
    }

    public static TutorialProgress active() {
        return new TutorialProgress(TutorialState.ACTIVE, TutorialStep.STARTER, false);
    }

    public TutorialState getState() {
        return state;
    }

    public void setState(TutorialState state) {
        this.state = state;
    }

    public TutorialStep getStep() {
        return step;
    }

    public void setStep(TutorialStep step) {
        this.step = step;
    }

    public boolean hasMinedFarmBlock() {
        return minedFarmBlock;
    }

    public void setMinedFarmBlock(boolean minedFarmBlock) {
        this.minedFarmBlock = minedFarmBlock;
    }
}
