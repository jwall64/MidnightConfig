package dev.jwall64.mdcfg.sqlv2;

import java.util.Properties;

public record SqlConnectionInfo(String driverClassName, String jdbcUrl, String username, String password, Properties additionalProperties) {

}
