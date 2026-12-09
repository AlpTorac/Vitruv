package tools.vitruv.framework.views;

import java.util.Collection;
import java.util.List;

import tools.vitruv.change.atomic.hid.HierarchicalId;
import tools.vitruv.change.composite.description.VitruviusChange;

public interface IChangeAcceptingView extends CommittableView {
	public List<VitruviusChange<HierarchicalId>> getAllChanges();

	public void addChange(VitruviusChange<HierarchicalId> change);

	public default void addChanges(Collection<VitruviusChange<HierarchicalId>> changesToAdd) {
		if (changesToAdd == null)
			return;

		changesToAdd.forEach((c) -> this.addChange(c));
	}

	public boolean removeChange(VitruviusChange<HierarchicalId> change);

	public void cleanChanges();
}
