package dev.jwall64.mdcfg.sql;

import java.util.Properties;

public record SqlConnectionInfo(String jdbcUrl, String username, String password, Properties additionalProperties) {

}
