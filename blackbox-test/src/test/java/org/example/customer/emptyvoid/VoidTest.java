package org.example.customer.emptyvoid;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import io.avaje.json.JsonDataException;
import io.avaje.jsonb.JsonType;
import io.avaje.jsonb.Jsonb;

public class VoidTest {
    Jsonb jsonb = Jsonb.builder().build();
    JsonType<Empty> jsonType = jsonb.type(Empty.class);

    @Test
    void nullVoid() {
      Empty empty = new Empty(null);
      String asJson = jsonType.toJson(empty);
      Empty fromJson = jsonType.fromJson(asJson);

      assertThat(fromJson.empty()).isEqualTo(null);
    }

    @Test
    void nonNullVoidThrows() {
      String badJson = "{empty: false}";
      assertThrows(JsonDataException.class, () -> jsonType.fromJson(badJson));
    }
}
