/**
 * Copyright (c) 2026 Contributors to the Eclipse Foundation.
 * All rights reserved.   This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v2.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/epl-v20.html
 */
package org.eclipse.emf.test.xml.xmi;


import static org.junit.Assert.assertEquals;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.xmi.XMLResource;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceImpl;
import org.junit.Before;
import org.junit.Test;


/**
 * XMI tests: loading preserves each occurrence of an object in a reference that isn't unique.
 */
public class NonUniqueReferenceTest
{
  private static final Map<?, ?> DEFER = Collections.singletonMap(XMLResource.OPTION_DEFER_IDREF_RESOLUTION, Boolean.TRUE);

  private EPackage ePackage;
  private EClass node;
  private EReference children;
  private EReference bag;

  @Before
  public void setUp() throws Exception
  {
    ePackage = EcoreFactory.eINSTANCE.createEPackage();
    ePackage.setName("graph");
    ePackage.setNsPrefix("graph");
    ePackage.setNsURI("http://www.example.org/graph");
    node = EcoreFactory.eINSTANCE.createEClass();
    node.setName("Node");
    ePackage.getEClassifiers().add(node);
    children = createReference("children");
    children.setContainment(true);
    bag = createReference("bag");
    bag.setUnique(false);
  }

  private EReference createReference(String name)
  {
    EReference eReference = EcoreFactory.eINSTANCE.createEReference();
    eReference.setName(name);
    eReference.setEType(node);
    eReference.setUpperBound(-1);
    node.getEStructuralFeatures().add(eReference);
    return eReference;
  }

  /**
   * The object is only found by its path once it has been read completely.
   */
  @Test
  public void testSelf() throws Exception
  {
    assertBag(null, 0, 0);
  }

  @Test
  public void testSelfAndOther() throws Exception
  {
    assertBag(null, 0, 1, 0);
  }

  @Test
  public void testSelfInLongList() throws Exception
  {
    assertBag(null, 0, 1, 2, 0, 1, 2, 0);
  }

  @Test
  public void testDeferred() throws Exception
  {
    assertBag(DEFER, 1, 1);
  }

  @Test
  public void testDeferredWithOther() throws Exception
  {
    assertBag(DEFER, 1, 2, 1, 1);
  }

  @Test
  public void testDeferredInLongList() throws Exception
  {
    assertBag(DEFER, 1, 2, 1, 2, 2, 1, 0, 1);
  }

  /**
   * Saves and loads a node with two children whose bag holds the nodes at the given indices: 0 is the node itself.
   */
  private void assertBag(Map<?, ?> options, Integer... expected) throws Exception
  {
    Resource resource = createResource();
    EObject root = ePackage.getEFactoryInstance().create(node);
    resource.getContents().add(root);
    getValues(root, children).add(ePackage.getEFactoryInstance().create(node));
    getValues(root, children).add(ePackage.getEFactoryInstance().create(node));
    for (int index : expected)
    {
      getValues(root, bag).add(getNodes(root).get(index));
    }
    assertEquals(Arrays.asList(expected), getBag(root));

    ByteArrayOutputStream out = new ByteArrayOutputStream();
    resource.save(out, null);
    Resource loadedResource = createResource();
    loadedResource.load(new ByteArrayInputStream(out.toByteArray()), options);
    assertEquals(Arrays.asList(expected), getBag(loadedResource.getContents().get(0)));
  }

  private Resource createResource()
  {
    Resource resource = new XMIResourceImpl(URI.createURI("graph.xmi"));
    ResourceSet resourceSet = new ResourceSetImpl();
    resourceSet.getPackageRegistry().put(ePackage.getNsURI(), ePackage);
    resourceSet.getResources().add(resource);
    return resource;
  }

  @SuppressWarnings("unchecked")
  private static List<EObject> getValues(EObject eObject, EReference eReference)
  {
    return (List<EObject>)eObject.eGet(eReference);
  }

  private List<EObject> getNodes(EObject root)
  {
    return Arrays.asList(root, getValues(root, children).get(0), getValues(root, children).get(1));
  }

  private List<Integer> getBag(EObject root)
  {
    Integer[] result = new Integer [getValues(root, bag).size()];
    for (int i = 0; i < result.length; ++i)
    {
      result[i] = getNodes(root).indexOf(getValues(root, bag).get(i));
    }
    return Arrays.asList(result);
  }
}
