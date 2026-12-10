package tools.vitruv.framework.vsum.internal;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.NotificationChain;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.common.util.EList;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.common.util.WrappedException;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.URIConverter;
import org.eclipse.emf.ecore.resource.impl.ExtensibleURIConverterImpl;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;

// License for org.eclipse.xtext.resource.ResourceSetReferencingResourceSetImpl
/*******************************************************************************
 * Copyright (c) 2009 itemis AG (http://www.itemis.eu) and others.
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/

// License for org.eclipse.xtext.resource.XtextResourceSet
/*******************************************************************************
 * Copyright (c) 2008 itemis AG (http://www.itemis.eu) and others.
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 *******************************************************************************/

/**
 * Derived from org.eclipse.xtext.resource.ResourceSetReferencingResourceSetImpl
 * and org.eclipse.xtext.resource.XtextResourceSet, source:
 * org.eclipse.xtext-2.43.0.jar
 */
public class CompositeResourceSetImpl extends ResourceSetImpl implements CompositeResourceSet {
    private final List<ResourceSet> referencedResourceSets = new ArrayList<ResourceSet>();

    private Map<URI, URI> normalizationMap = new HashMap<URI, URI>();

    private UriChangeListener uriChangeListener = new UriChangeListener();

    public CompositeResourceSetImpl() {
        setURIResourceMap(new HashMap<URI, Resource>());
        resources = createResourceList();
    }

    @Override
    public Map<URI, URI> getNormalizationMap() {
        return Collections.unmodifiableMap(normalizationMap);
    }

    @Override
    public List<ResourceSet> getReferencedResourceSets() {
        return referencedResourceSets;
    }

    @Override
    public Map<ResourceSet, Adapter> addAdaptersToAllResourceSets(Function<ResourceSet, Adapter> adapterGenFunc) {
        var resSetToAdapterMap = new LinkedHashMap<ResourceSet, Adapter>();

        var thisAdapter = adapterGenFunc.apply(this);
        if (thisAdapter != null) {
            this.eAdapters().add(thisAdapter);
            resSetToAdapterMap.put(this, thisAdapter);
        }

        getReferencedResourceSets().forEach(rs -> {
            var resAdapter = adapterGenFunc.apply(rs);
            if (resAdapter != null) {
                rs.eAdapters().add(resAdapter);
                resSetToAdapterMap.put(rs, resAdapter);
            }
        });

        return resSetToAdapterMap;
    }

    @Override
    public EObject getEObject(URI uri, boolean loadOnDemand) {
        Resource resource = getResource(uri.trimFragment(), loadOnDemand);
        return resource.getEObject(uri.fragment());
    }

    @Override
    public Resource getResource(URI uri, boolean loadOnDemand) {
        // ResourceSetReferencingResourceSetImpl.getResource(...)

        Resource resource = findResourceInResourceSet(uri, this);
        Iterator<ResourceSet> iterator = referencedResourceSets.iterator();
        while (resource == null && iterator.hasNext()) {
            resource = findResourceInResourceSet(uri, iterator.next());
        }
        if (resource != null)
            return load(resource, loadOnDemand);

        // XtextResourceSet.getResource(...)

        Map<URI, Resource> map = getURIResourceMap();
        if (map == null || resourceLocator != null)
            return super.getResource(uri, loadOnDemand);
        resource = map.get(uri);
        if (resource == null) {
            URI normalizedURI = getURIConverter().normalize(uri);
            resource = map.get(normalizedURI);
            if (resource != null) {
                normalizationMap.put(uri, normalizedURI);
            }
        }
        if (resource != null) {
            if (loadOnDemand && !resource.isLoaded()) {
                demandLoadHelper(resource);
            }
            return resource;
        }

        Resource delegatedResource = delegatedGetResource(uri, loadOnDemand);
        if (delegatedResource != null) {
            return delegatedResource;
        }

        if (loadOnDemand) {
            resource = demandCreateResource(uri);
            if (resource == null) {
                throw new RuntimeException(
                        "Cannot create a resource for '" + uri + "'; a registered resource factory is needed");
            }

            demandLoadHelper(resource);

            return resource;
        }

        return null;
    }

    @Override
    public Resource findResourceInResourceSet(URI uri, ResourceSet set) {
        EList<Resource> resources = set.getResources();
        for (Resource resource : resources) {
            if (resource.getURI().equals(uri))
                return resource;
        }
        return null;
    }

    private Resource load(Resource resource, boolean loadOnDemand) {
        if (loadOnDemand)
            try {
                resource.load(resource.getResourceSet().getLoadOptions());
            } catch (IOException e) {
                throw new WrappedException(e);
            }
        return resource;
    }

    protected class UriChangeListener extends AdapterImpl {
        public UriChangeListener() {}

        @Override
        public void notifyChanged(Notification notification) {
            final Map<URI, Resource> map = getURIResourceMap();
            if (map != null && notification.getFeatureID(Resource.class) == Resource.RESOURCE__URI
                    && notification.getNotifier() instanceof Resource) {
                URI oldOne = (URI) notification.getOldValue();
                Resource resource = (Resource) notification.getNotifier();
                updateURI(resource, oldOne, map);
            }
            super.notifyChanged(notification);
        }
    }

    protected void updateURI(Resource resource, URI old, final Map<URI, Resource> uriResourceMap) {
        uriResourceMap.remove(old);
        URI oldNormalized = normalizationMap.remove(old);
        if (old != null && !old.equals(oldNormalized)) {
            uriResourceMap.remove(oldNormalized);
        }
        registerURI(resource);
    }

    protected UriChangeListener getUriChangeListener() {
        return uriChangeListener;
    }

    protected void registerURI(Resource resource) {
        Map<URI, Resource> map = getURIResourceMap();
        if (map != null) {
            final URI uri = resource.getURI();
            if (uri != null) {
                URI normalized = getURIConverter().normalize(uri);
                if (!normalized.equals(uri)) {
                    Resource previous = map.put(normalized, resource);
                    if (previous != null && previous != resource) {
                        throw new IllegalStateException("A resource with the normalized URI '" + normalized
                                + "' was already registered. The resource with the URI '" + previous
                                + "' is no longer registered with the normalized form.");
                    }
                }
                normalizationMap.put(uri, normalized);
            }
            Resource previous = map.put(uri, resource);
            if (previous != null && previous != resource) {
                throw new IllegalStateException(
                        "A different resource with the URI '" + uri + "' was already registered.");
            }
        }
    }

    /**
     * adds the added resource to the {@link ResourceSetImpl#getURIResourceMap()}.
     */
    protected class ResourcesList extends ResourceSetImpl.ResourcesEList<Resource> {
        public ResourcesList() {}

        @Override
        protected NotificationChain inverseAdd(Resource resource, NotificationChain notifications) {
            NotificationChain chain = super.inverseAdd(resource, notifications);
            resource.eAdapters().add(getUriChangeListener());
            registerURI(resource);
            return chain;
        }

        @Override
        protected NotificationChain inverseRemove(Resource resource, NotificationChain notifications) {
            URI uri = resource.getURI();
            if (uri != null) {
                URI normalize = getURIConverter().normalize(uri);
                Iterator<URI> i = normalizationMap.values().iterator();
                while (i.hasNext()) {
                    if (i.next().equals(normalize)) {
                        i.remove();
                    }
                }
            }
            final NotificationChain inverseRemove = super.inverseRemove(resource, notifications);
            resource.eAdapters().remove(getUriChangeListener());
            return inverseRemove;
        }

        @Override
        protected void doClear() {
            super.doClear();
            // don't iterate the values of the map per resource but just clear it all at
            // once
            getURIResourceMap().clear();
            normalizationMap.clear();
        }

    }

    protected ResourcesList createResourceList() {
        return new ResourcesList();
    }

    @Override
    public URIConverter getURIConverter() {
        if (uriConverter == null) {
            uriConverter = new ExtensibleURIConverterImpl() {
                @Override
                public URI normalize(URI uri) {
                    URI normalizedURI = normalizationMap.get(uri);
                    if (normalizedURI != null) {
                        return normalizedURI;
                    }
                    return super.normalize(uri);
                }
            };
        }
        return uriConverter;
    }

}