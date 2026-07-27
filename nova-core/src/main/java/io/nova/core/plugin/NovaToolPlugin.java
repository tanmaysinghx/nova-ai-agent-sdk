package io.nova.core.plugin;

import java.util.List;

/**
 * SPI interface allowing external JARs to register Tools via Java ServiceLoader.
 */
public interface NovaToolPlugin {
    List<Object> getTools();
}
