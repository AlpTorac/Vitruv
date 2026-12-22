package tools.vitruv.framework.vsum.internal;

import tools.vitruv.change.atomic.uuid.Uuid;
import tools.vitruv.change.atomic.uuid.UuidResolver;
import tools.vitruv.change.composite.description.VitruviusChangeResolver;
import tools.vitruv.change.composite.description.VitruviusChangeResolverFactory;
import tools.vitruv.change.correspondence.Correspondence;
import tools.vitruv.change.correspondence.view.EditableCorrespondenceModelView;
import tools.vitruv.framework.vsum.helper.VsumFileSystemLayout;

public class ContextAwareResourceRepository extends ResourceRepositoryImpl {
    private EditableCorrespondenceModelView<Correspondence> corViewOverride;
    private UuidResolver uuidResolverOverride;
    private VitruviusChangeResolver<Uuid> changeResolverOverride;
    
    public ContextAwareResourceRepository(VsumFileSystemLayout fileSystemLayout) {
        super(fileSystemLayout);
    }

    public EditableCorrespondenceModelView<Correspondence> getOriginalCorrespondenceView() {
        return super.getCorrespondenceModel();
    }

    public UuidResolver getOriginalUuidResolver() {
        return super.getUuidResolver();
    }

    public VitruviusChangeResolver<Uuid> getOriginalChangeResolver() {
        return super.getChangeResolver();
    }

    @Override
    public UuidResolver getUuidResolver() {
        return uuidResolverOverride != null ? uuidResolverOverride : getOriginalUuidResolver();
    }

    @Override
    public VitruviusChangeResolver<Uuid> getChangeResolver() {
        return changeResolverOverride != null ? changeResolverOverride : getOriginalChangeResolver();
    }

    @Override
    public EditableCorrespondenceModelView<Correspondence> getCorrespondenceModel() {
        return corViewOverride != null ? corViewOverride : getOriginalCorrespondenceView();
    }

    public void setUuidResolverOverride(UuidResolver resolver) {
        this.uuidResolverOverride = resolver;
        this.changeResolverOverride = VitruviusChangeResolverFactory.forUuids(this.uuidResolverOverride);
    }

    public void setCorrespondenceViewOverride(EditableCorrespondenceModelView<Correspondence> corView) {
        this.corViewOverride = corView;
    }
}
