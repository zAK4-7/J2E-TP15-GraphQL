package com.example.banque.exceptions;

import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Component;

/**
 * Turns the exceptions thrown by the data fetchers into clean GraphQL errors.
 *
 * <p>A plain RuntimeException (e.g. "Compte 42 not found") is reported as a
 * BAD_REQUEST with a readable message, while anything else becomes an
 * INTERNAL_ERROR whose details are hidden from the client.</p>
 */
@Component
public class GraphQLExceptionHandler extends DataFetcherExceptionResolverAdapter {

    @Override
    protected GraphQLError resolveToSingleError(Throwable ex, DataFetchingEnvironment env) {
        if (ex instanceof BusinessException || ex instanceof IllegalArgumentException) {
            return GraphqlErrorBuilder.newError(env)
                    .message(ex.getMessage())
                    .errorType(ErrorType.BAD_REQUEST)
                    .build();
        }

        // Unexpected failure: hide the internal details
        return GraphqlErrorBuilder.newError(env)
                .message("Internal error while processing the request")
                .errorType(ErrorType.INTERNAL_ERROR)
                .build();
    }
}