package edu.lyra.members.api.config.web;

import java.math.BigDecimal;

import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ListParametersDescriptionTest {

    private final ListParametersDescription customizer = new ListParametersDescription();
    private final Parameter                 page       = new Parameter().name("page").schema(new IntegerSchema());
    private final Parameter                 size       = new Parameter().name("size").schema(new IntegerSchema());
    private final Parameter                 sort       =
            new Parameter().name("sort").schema(new ArraySchema().items(new StringSchema()));
    private final Parameter                 other      = new Parameter().name("schoolId").schema(new StringSchema());

    @Test
    void theParametersOfAListSayWhatItAccepts() {
        this.describe("page");
        assertThat(this.page.getSchema().getMaximum()).isEqualTo(BigDecimal.valueOf(1_073_741));
        assertThat(this.size.getSchema().getMaximum()).isEqualTo(BigDecimal.valueOf(2000));
        assertThat(this.sort.getDescription()).startsWith("Some of id, name, each once at most, and then asc");
        assertThat(this.sort.getSchema().getItems().getPattern())
                .isEqualTo("^(?!.*\\b(id|name)\\b.*\\b\\1\\b)(id|name)(,(id|name)){0,1}(,(asc|desc))?$");
        assertThat(this.sort.getSchema().getMaxItems()).isEqualTo(1);
        assertThat(this.other).isEqualTo(new Parameter().name("schoolId").schema(new StringSchema()));
    }

    private void describe(final String method) {
        final Operation operation = new Operation().addParametersItem(this.page).addParametersItem(this.size)
                                                   .addParametersItem(this.sort).addParametersItem(this.other);
        assertThat(this.customizer.customize(operation, OpenApiHandlers.of(method))).isSameAs(operation);
    }

    @Test
    void anyOtherOperationStaysAsItIs() {
        this.describe("get");
        assertThat(this.size.getSchema().getMaximum()).isNull();
        assertThat(this.sort.getDescription()).isNull();
    }

    @Test
    void aListWithoutParametersStaysAsItIs() {
        final Operation operation = new Operation();
        assertThat(this.customizer.customize(operation, OpenApiHandlers.of("page")).getParameters()).isNull();
    }

}
