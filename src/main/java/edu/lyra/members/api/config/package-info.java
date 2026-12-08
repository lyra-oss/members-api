/**
 * The shared kernel: persistence, security, observability and web infrastructure.
 */
@org.springframework.modulith.ApplicationModule(
        type = org.springframework.modulith.ApplicationModule.Type.OPEN,
        allowedDependencies = "exceptions"
)
package edu.lyra.members.api.config;
