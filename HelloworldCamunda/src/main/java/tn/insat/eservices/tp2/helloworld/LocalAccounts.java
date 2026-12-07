package tn.insat.eservices.tp2.helloworld;

import org.camunda.bpm.engine.*;
import org.camunda.bpm.engine.authorization.*;
import org.camunda.bpm.engine.filter.Filter;
import org.camunda.bpm.engine.identity.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class LocalAccounts implements ApplicationRunner {
    private final ProcessEngine engine;
    private final String password;

    LocalAccounts(ProcessEngine engine, @Value("${tp2.john-password}") String password) {
        this.engine = engine;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        IdentityService identity = engine.getIdentityService();
        if (identity.createUserQuery().userId("john").count() == 0) {
            User john = identity.newUser("john");
            john.setFirstName("John");
            john.setPassword(password);
            identity.saveUser(john);
        }
        grant(Resources.APPLICATION, "tasklist", Permissions.ACCESS);
        grant(Resources.PROCESS_DEFINITION, "helloworld", Permissions.READ, Permissions.CREATE_INSTANCE);
        grant(Resources.PROCESS_INSTANCE, Authorization.ANY, Permissions.CREATE);
        for (Filter filter : engine.getFilterService().createFilterQuery().filterName("Toutes les taches").list()) {
            grant(Resources.FILTER, filter.getId(), Permissions.READ);
        }
    }

    private void grant(Resource resource, String id, Permission... permissions) {
        AuthorizationService service = engine.getAuthorizationService();
        Authorization grant = service.createAuthorizationQuery().userIdIn("john").resourceType(resource)
                .resourceId(id).authorizationType(Authorization.AUTH_TYPE_GRANT).singleResult();
        if (grant == null) {
            grant = service.createNewAuthorization(Authorization.AUTH_TYPE_GRANT);
            grant.setUserId("john");
            grant.setResource(resource);
            grant.setResourceId(id);
        }
        for (Permission permission : permissions) {
            grant.addPermission(permission);
        }
        service.saveAuthorization(grant);
    }
}
