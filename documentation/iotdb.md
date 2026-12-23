# Apache IoTDB Table Model

Ontop supports Apache IoTDB 2.x through its table model and JDBC driver.

## Requirements

- Apache IoTDB 2.0.12 (tested) and `org.apache.iotdb:iotdb-jdbc:2.0.12`
- Java 17 at runtime: the 2.0.12 JDBC driver uses Java 17 bytecode. The Ontop
  build itself still compiles with Java 11.
- The connector targets the table model. The JDBC URL must include
  `sql_dialect=table`.

## JDBC configuration

```properties
jdbc.url = jdbc:iotdb://localhost:6667/iotdb_test?sql_dialect=table&time_zone=UTC
jdbc.user = root
jdbc.password = root
jdbc.driver = org.apache.iotdb.jdbc.IoTDBDriver
```

The `time_zone` parameter is optional; the example uses UTC. Create the target
database before connecting.

## Example mapping

```obda
[PrefixDeclaration]
:    http://example.org/iotdb/
xsd: http://www.w3.org/2001/XMLSchema#

[MappingDeclaration] @collection [[
mappingId  sensor
target     :sensor/{device}/{time} a :Sensor ; :temperature {temperature} ; :timestamp {time} .
source     SELECT time, device, temperature FROM sensor
]]
```

IoTDB table-model primary keys combine the `TIME` column with `TAG` columns;
the metadata provider exposes these as a composite primary key.

## Function support boundaries

The connector implements the common string, hash, date/time and
type-conversion functions used by the lightweight test suite, including
`REGEX` (translated to IoTDB's full-match `REGEXP_LIKE`) and `STRAFTER`.

- `SHA384`, `UUID`, `TZ` and `NULLIF` are rejected with an
  `UnsupportedOperationException` rather than being translated to invalid SQL.
- IoTDB has no decimal type. Decimal literals converted by `xsd:decimal(...)`
  keep canonical lexical form and precision when converted back to strings;
  arithmetic on decimals uses IoTDB's `DOUBLE` representation.
- Integer `SUM` is evaluated by IoTDB as a `DOUBLE` aggregate. Sums whose sum
  of absolute inputs reaches the exact-`DOUBLE` limit (2^53) fail explicitly
  instead of being silently rounded or saturated.

## Lightweight tests

Start Apache IoTDB 2.0.12 on `localhost:6667`, then run the profile-specific
test group:

```bash
cd test/lightweight-tests
../../mvnw -Piotdb -Dgroups="iotdblighttests" -DskipTests=false test
```

The `iotdb` profile is required: it provides `iotdb-jdbc` 2.0.12 together with
the compatible Thrift 0.24.0 dependency. Without the profile the test class
fails immediately with a message pointing to the missing profile.
