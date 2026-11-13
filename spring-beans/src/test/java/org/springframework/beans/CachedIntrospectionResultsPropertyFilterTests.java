/*
 * Copyright 2002-2026 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.springframework.beans;

import java.beans.PropertyDescriptor;
import java.net.URL;
import java.security.ProtectionDomain;

import org.junit.Test;

import org.springframework.util.ClassUtils;

import static org.junit.Assert.*;
import static org.junit.Assume.*;

/**
 * Property filtering of {@link CachedIntrospectionResults} against class loader
 * access through bean property paths (CVE-2022-22965), as refined in 5.3.18
 * ("Refine PropertyDescriptor filtering") and backported to 4.3.30.1.
 *
 * @author LuxLabs
 */
public class CachedIntrospectionResultsPropertyFilterTests {

	private static final boolean classHasModule = ClassUtils.hasMethod(Class.class, "getModule");


	@Test
	public void classModuleClassLoaderIsNotReadable() {
		assumeTrue("Class.getModule() requires JDK 9+", classHasModule);
		BeanWrapper bw = new BeanWrapperImpl(new SimpleBean());
		assertFalse(bw.isReadableProperty("class.module"));
		assertFalse(bw.isReadableProperty("class.module.classLoader"));
		try {
			bw.getPropertyValue("class.module.classLoader");
			fail("Should have thrown NotReadablePropertyException");
		}
		catch (NotReadablePropertyException ex) {
			// expected
		}
	}

	@Test
	public void classModuleClassLoaderIsNotWritable() {
		assumeTrue("Class.getModule() requires JDK 9+", classHasModule);
		BeanWrapper bw = new BeanWrapperImpl(new SimpleBean());
		// ClassLoader.setDefaultAssertionStatus(boolean) is a write-only bean property of every ClassLoader
		assertFalse(bw.isWritableProperty("class.module.classLoader.defaultAssertionStatus"));
		try {
			bw.setPropertyValue("class.module.classLoader.defaultAssertionStatus", "false");
			fail("Should have thrown NotWritablePropertyException");
		}
		catch (NotWritablePropertyException ex) {
			// expected
		}
	}

	@Test
	public void classClassLoaderAndProtectionDomainAreNotAccessible() {
		BeanWrapper bw = new BeanWrapperImpl(new SimpleBean());
		assertFalse(bw.isReadableProperty("class.classLoader"));
		assertFalse(bw.isReadableProperty("class.protectionDomain"));
		assertFalse(bw.isWritableProperty("class.classLoader.defaultAssertionStatus"));
		try {
			bw.getPropertyValue("class.classLoader");
			fail("Should have thrown NotReadablePropertyException");
		}
		catch (NotReadablePropertyException ex) {
			// expected
		}
		try {
			bw.setPropertyValue("class.classLoader.defaultAssertionStatus", "false");
			fail("Should have thrown NotWritablePropertyException");
		}
		catch (NotWritablePropertyException ex) {
			// expected
		}
	}

	@Test
	public void classPropertiesOtherThanNamesAreNotReadable() {
		BeanWrapper bw = new BeanWrapperImpl(new SimpleBean());
		assertFalse(bw.isReadableProperty("class.package"));
		assertFalse(bw.isReadableProperty("class.superclass"));
		assertFalse(bw.isReadableProperty("class.interface"));
	}

	@Test
	public void classNameVariantsRemainReadable() {
		BeanWrapper bw = new BeanWrapperImpl(new SimpleBean());
		assertTrue(bw.isReadableProperty("class"));
		assertTrue(bw.isReadableProperty("class.name"));
		assertTrue(bw.isReadableProperty("class.simpleName"));
		assertEquals(SimpleBean.class.getName(), bw.getPropertyValue("class.name"));
		assertEquals(SimpleBean.class.getSimpleName(), bw.getPropertyValue("class.simpleName"));
		assertEquals(SimpleBean.class.getCanonicalName(), bw.getPropertyValue("class.canonicalName"));
	}

	@Test
	public void classDescriptorsAreOnlyStringNameVariants() {
		PropertyDescriptor[] pds = CachedIntrospectionResults.forClass(Class.class).getPropertyDescriptors();
		assertTrue(pds.length > 0);
		for (PropertyDescriptor pd : pds) {
			assertTrue("Unexpected Class property '" + pd.getName() + "'",
					"name".equals(pd.getName()) || (pd.getName().endsWith("Name") && String.class == pd.getPropertyType()));
		}
	}

	@Test
	public void classLoaderTypedPropertyIsNotExposed() {
		BeanWrapper bw = new BeanWrapperImpl(new ClassLoaderHolder());
		assertFalse(bw.isReadableProperty("loader"));
		assertFalse(bw.isWritableProperty("loader"));
		assertFalse(bw.isReadableProperty("loader.parent"));
		assertNull(CachedIntrospectionResults.forClass(ClassLoaderHolder.class).getPropertyDescriptor("loader"));
		try {
			bw.getPropertyValue("loader");
			fail("Should have thrown NotReadablePropertyException");
		}
		catch (NotReadablePropertyException ex) {
			// expected
		}
		try {
			bw.setPropertyValue("loader", getClass().getClassLoader());
			fail("Should have thrown NotWritablePropertyException");
		}
		catch (NotWritablePropertyException ex) {
			// expected
		}
		// other properties of the same bean stay accessible
		assertTrue(bw.isReadableProperty("label"));
		assertTrue(bw.isWritableProperty("label"));
	}

	@Test
	public void classLoaderSubtypePropertyIsNotExposed() {
		BeanWrapper bw = new BeanWrapperImpl(new ClassLoaderSubtypeHolder());
		assertFalse(bw.isReadableProperty("overridingLoader"));
	}

	@Test
	public void protectionDomainTypedPropertyIsNotExposed() {
		BeanWrapper bw = new BeanWrapperImpl(new ProtectionDomainHolder());
		assertFalse(bw.isReadableProperty("domain"));
		assertFalse(bw.isReadableProperty("domain.classLoader"));
		assertNull(CachedIntrospectionResults.forClass(ProtectionDomainHolder.class).getPropertyDescriptor("domain"));
	}

	@Test
	public void classLoaderPropertyFromInterfaceDefaultMethodIsNotExposed() {
		BeanWrapper bw = new BeanWrapperImpl(new DefaultLoaderBean());
		assertFalse(bw.isReadableProperty("defaultLoader"));
		assertFalse(bw.isReadableProperty("defaultDomain"));
		assertNull(CachedIntrospectionResults.forClass(DefaultLoaderBean.class).getPropertyDescriptor("defaultLoader"));
		assertNull(CachedIntrospectionResults.forClass(DefaultLoaderBean.class).getPropertyDescriptor("defaultDomain"));
		// a regular default method property of the same interface stays accessible
		assertTrue(bw.isReadableProperty("defaultLabel"));
		assertEquals("default", bw.getPropertyValue("defaultLabel"));
	}

	@Test
	public void urlContentIsNotReadable() throws Exception {
		UrlHolder holder = new UrlHolder();
		holder.setUrl(new URL("http://127.0.0.1:18430/"));
		BeanWrapper bw = new BeanWrapperImpl(holder);
		assertFalse(bw.isReadableProperty("url.content"));
		assertNull(CachedIntrospectionResults.forClass(URL.class).getPropertyDescriptor("content"));
		// the URL attributes stay readable
		assertEquals("127.0.0.1", bw.getPropertyValue("url.host"));
		assertEquals(18430, bw.getPropertyValue("url.port"));
	}


	public static class SimpleBean {

		private String name;

		public String getName() {
			return this.name;
		}

		public void setName(String name) {
			this.name = name;
		}
	}


	public static class ClassLoaderHolder {

		private ClassLoader loader = getClass().getClassLoader();

		private String label;

		public ClassLoader getLoader() {
			return this.loader;
		}

		public void setLoader(ClassLoader loader) {
			this.loader = loader;
		}

		public String getLabel() {
			return this.label;
		}

		public void setLabel(String label) {
			this.label = label;
		}
	}


	public static class ClassLoaderSubtypeHolder {

		public ClassLoader getParentLoader() {
			return getClass().getClassLoader();
		}

		public org.springframework.core.OverridingClassLoader getOverridingLoader() {
			return new org.springframework.core.OverridingClassLoader(getClass().getClassLoader());
		}
	}


	public static class ProtectionDomainHolder {

		public ProtectionDomain getDomain() {
			return getClass().getProtectionDomain();
		}
	}


	public interface LoaderAccess {

		default ClassLoader getDefaultLoader() {
			return getClass().getClassLoader();
		}

		default ProtectionDomain getDefaultDomain() {
			return getClass().getProtectionDomain();
		}

		default String getDefaultLabel() {
			return "default";
		}
	}


	public static class DefaultLoaderBean implements LoaderAccess {
	}


	public static class UrlHolder {

		private URL url;

		public URL getUrl() {
			return this.url;
		}

		public void setUrl(URL url) {
			this.url = url;
		}
	}

}
