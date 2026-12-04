/*
 * Copyright 2026 the original author or authors.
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

package org.springframework.web.bind;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import org.springframework.validation.FieldError;
import org.springframework.validation.MapBindingResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class EscapedFieldErrorsTests {

	@Test
	public void escapesMessagesAndRejectedValuesOfAllFieldErrors() {
		MapBindingResult source = new MapBindingResult(Collections.emptyMap(), "form");
		source.addError(new FieldError("form", "name", "R&D", false,
				new String[] {"invalid.name"}, null, "Research & development"));
		source.addError(new FieldError("form", "team", "Sales & service", false,
				null, null, "Choose sales & service"));
		EscapedErrors errors = new EscapedErrors(source);

		FieldError firstError = errors.getFieldError();
		assertEquals("R&amp;D", firstError.getRejectedValue());
		assertEquals("Research &amp; development", firstError.getDefaultMessage());
		assertEquals("invalid.name", firstError.getCode());

		List<FieldError> fieldErrors = errors.getFieldErrors();
		assertEquals(2, fieldErrors.size());
		assertEquals(firstError, fieldErrors.get(0));
		assertEquals("Sales &amp; service", fieldErrors.get(1).getRejectedValue());
		assertEquals("Choose sales &amp; service", fieldErrors.get(1).getDefaultMessage());
		assertEquals("R&D", source.getFieldError().getRejectedValue());
	}

	@Test
	public void retainsEmptyResultsAndOptionalMessages() {
		MapBindingResult source = new MapBindingResult(Collections.emptyMap(), "form");
		EscapedErrors errors = new EscapedErrors(source);

		assertNull(errors.getFieldError());
		assertTrue(errors.getFieldErrors().isEmpty());

		source.addError(new FieldError("form", "count", 42, false, null, null, null));
		FieldError error = errors.getFieldError();
		assertEquals(42, error.getRejectedValue());
		assertNull(error.getDefaultMessage());
		assertEquals(error, errors.getFieldErrors().get(0));
	}

}
