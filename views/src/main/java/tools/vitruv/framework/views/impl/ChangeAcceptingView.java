package tools.vitruv.framework.views.impl;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkState;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.ResourceSet;

import tools.vitruv.change.atomic.hid.HierarchicalId;
import tools.vitruv.change.composite.description.VitruviusChange;
import tools.vitruv.change.composite.description.VitruviusChangeFactory;
import tools.vitruv.framework.views.ChangeableViewSource;
import tools.vitruv.framework.views.CommittableView;
import tools.vitruv.framework.views.IChangeAcceptingView;
import tools.vitruv.framework.views.ViewSelection;
import tools.vitruv.framework.views.ViewSelector;
import tools.vitruv.framework.views.ViewType;
import tools.vitruv.framework.views.changederivation.StateBasedChangeResolutionStrategy;

public class ChangeAcceptingView implements ModifiableView, IChangeAcceptingView {
    private final BasicView view;

    private List<VitruviusChange<HierarchicalId>> unresolvedChangesToPropagate = new ArrayList<>();

    protected ChangeAcceptingView(BasicView view) {
        checkArgument(view != null, "view must not be null");
        checkState(!view.isModified(), "view must not be modified");
        this.view = view;
    }

    @Override
    public List<VitruviusChange<HierarchicalId>> getAllChanges() {
        return List.copyOf(unresolvedChangesToPropagate);
    }

    @Override
    public void addChange(VitruviusChange<HierarchicalId> change) {
        this.unresolvedChangesToPropagate.add(change);
    }

    @Override
    public boolean removeChange(VitruviusChange<HierarchicalId> change) {
        return this.unresolvedChangesToPropagate.remove(change);
    }

    @Override
    public void cleanChanges() {
        this.unresolvedChangesToPropagate.clear();
    }

    @Override
    public Collection<EObject> getRootObjects() {
        return view.getRootObjects();
    }

    @Override
    public boolean isModified() {
        return view.isModified();
    }

    @Override
    public boolean isOutdated() {
        return view.isOutdated();
    }

    @Override
    public void update() {
        cleanChanges();
        view.update();
    }

    @Override
    public boolean isClosed() {
        return view.isClosed();
    }

    @Override
    public void registerRoot(EObject object, URI persistAt) {
        view.registerRoot(object, persistAt);
    }

    @Override
    public void moveRoot(EObject object, URI newLocation) {
        view.moveRoot(object, newLocation);
    }

    @Override
    public ViewSelection getSelection() {
        return view.getSelection();
    }

    @Override
    public ViewType<? extends ViewSelector> getViewType() {
        return view.getViewType();
    }

    @Override
    public CommittableView withChangeRecordingTrait() {
        return view.withChangeRecordingTrait();
    }

    @Override
    public CommittableView withChangeDerivingTrait(StateBasedChangeResolutionStrategy changeResolutionStrategy) {
        return view.withChangeDerivingTrait(changeResolutionStrategy);
    }

    @Override
    public IChangeAcceptingView withChangeAcceptingTrait() {
        return view.withChangeAcceptingTrait();
    }

    @Override
    public void close() throws Exception {
        view.close();
    }

    @Override
    public void commitChanges() {
        VitruviusChange<HierarchicalId> allChangesToPropagate = VitruviusChangeFactory.getInstance()
                .createCompositeChange(unresolvedChangesToPropagate);
        view.getViewType().commitViewChanges(this, allChangesToPropagate);
        view.setViewChanged(false);
    }

    @Override
    public void modifyContents(Consumer<ResourceSet> modificationFunction) {
        view.modifyContents(modificationFunction);
    }

    @Override
    public ChangeableViewSource getViewSource() {
        return view.getViewSource();
    }
}
