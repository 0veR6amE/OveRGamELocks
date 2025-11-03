package overgame.locks.container;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.AbstractContainerMenu;

public class KeymakerTableContainer extends SimpleContainer {
    private boolean suppressUpdates = false;
    public AbstractContainerMenu menu;

    public KeymakerTableContainer(AbstractContainerMenu menu, int size) {
        super(size);
        this.menu = menu;
    }

    @Override
    public void setChanged() {
        if (!this.suppressUpdates && this.menu != null) {
            this.menu.slotsChanged(this);
        }
        super.setChanged();
    }

    public void setSuppressUpdates(boolean suppressUpdates) {
        this.suppressUpdates = suppressUpdates;
    }
}