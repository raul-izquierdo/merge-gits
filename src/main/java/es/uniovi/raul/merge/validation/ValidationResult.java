package es.uniovi.raul.merge.validation;

import es.uniovi.raul.merge.debug.Debug;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Result of validating repository paths and parameters.
 *
 * This class is just used as the return type of the validation method, and is not intended to be used outside of that context.
 *
 * @param valid  whether the validation passed
 * @param errors list of error messages (empty if valid)
 */
public record ValidationResult(boolean valid, List<String> errors) {

    /**
     * Creates a validation result.
     *
     * @param valid  whether the validation passed
     * @param errors list of error messages
     */
    public ValidationResult {
        Debug.notNull(errors, "errors");
        errors = Collections.unmodifiableList(new ArrayList<>(errors));
    }
}
