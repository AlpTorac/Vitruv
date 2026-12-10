package tools.vitruv.framework.vsum.internal;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;

public interface CompositeResourceSet extends ResourceSet {
    public Map<URI, URI> getNormalizationMap();

    /**
     * @return All resource sets that are nested in this instance.
     */
    public List<ResourceSet> getReferencedResourceSets();

    /**
     * Uses the given function to generate adapters for each resource set, including
     * this one.
     * 
     * @param adapterGenFunc A function that generated adapter instances for given
     *                       resource sets
     * 
     * @return A mapping of all resource sets (including this one) to the adapters
     *         that were created and registered.
     */
    public Map<ResourceSet, Adapter> addAdaptersToAllResourceSets(Function<ResourceSet, Adapter> adapterGenFunc);

    public default Map<ResourceSet, Adapter> addAdaptersToAllResourceSets(Supplier<Adapter> adapterGen) {
        return addAdaptersToAllResourceSets(rs -> adapterGen.get());
    }

    public Resource findResourceInResourceSet(URI uri, ResourceSet set);
}
