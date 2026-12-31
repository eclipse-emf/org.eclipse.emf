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
import java.util.List;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceImpl;
import org.junit.Before;
import org.junit.Test;


/**
 * XMI tests: loading preserves the order of a many-to-many bidirectional reference of an object that refers to itself.
 */
public class SelfReferenceOrderTest
{
  private EPackage ePackage;
  private EClass node;
  private EReference targets;
  private EReference sources;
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
    targets = createReference("targets");
    sources = createReference("sources");
    targets.setEOpposite(sources);
    sources.setEOpposite(targets);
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
   * The self reference is read twice, first as the target and then as the last source.
   */
  @Test
  public void testLastSource() throws Exception
  {
    List<EObject> nodes = createNodes(3);
    getValues(nodes.get(2), sources).addAll(nodes);
    assertOrder(nodes, 2, sources, 0, 1, 2);
  }

  @Test
  public void testMiddleSource() throws Exception
  {
    List<EObject> nodes = createNodes(4);
    getValues(nodes.get(2), sources).addAll(Arrays.asList(nodes.get(1), nodes.get(2), nodes.get(0), nodes.get(3)));
    assertOrder(nodes, 2, sources, 1, 2, 0, 3);
  }

  /**
   * An object that is defined later is only added at the end of the document.
   */
  @Test
  public void testForwardReferenceBeforeSelf() throws Exception
  {
    List<EObject> nodes = createNodes(3);
    getValues(nodes.get(1), sources).addAll(Arrays.asList(nodes.get(0), nodes.get(2), nodes.get(1)));
    assertOrder(nodes, 1, sources, 0, 2, 1);
  }

  /**
   * A reference that isn't unique can hold the object itself more than once.
   */
  @Test
  public void testNonUnique() throws Exception
  {
    List<EObject> nodes = createNodes(2);
    getValues(nodes.get(1), bag).addAll(Arrays.asList(nodes.get(1), nodes.get(0), nodes.get(1)));
    assertOrder(nodes, 1, bag, 1, 0, 1);
  }

  private List<EObject> createNodes(int count)
  {
    Resource resource = createResource();
    for (int i = 0; i < count; ++i)
    {
      resource.getContents().add(ePackage.getEFactoryInstance().create(node));
    }
    return resource.getContents();
  }

  private Resource createResource()
  {
    Resource resource = new XMIResourceImpl(URI.createURI("graph.xmi"))
      {
        @Override
        protected boolean useUUIDs()
        {
          return true;
        }
      };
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

  private void assertOrder(List<EObject> nodes, int index, EReference eReference, Integer... expected) throws Exception
  {
    assertEquals(Arrays.asList(expected), getIndices(nodes, index, eReference));

    ByteArrayOutputStream out = new ByteArrayOutputStream();
    nodes.get(0).eResource().save(out, null);
    Resource resource = createResource();
    resource.load(new ByteArrayInputStream(out.toByteArray()), null);
    assertEquals(Arrays.asList(expected), getIndices(resource.getContents(), index, eReference));
  }

  private static List<Integer> getIndices(List<EObject> nodes, int index, EReference eReference)
  {
    Integer[] result = new Integer [getValues(nodes.get(index), eReference).size()];
    for (int i = 0; i < result.length; ++i)
    {
      result[i] = nodes.indexOf(getValues(nodes.get(index), eReference).get(i));
    }
    return Arrays.asList(result);
  }
}
