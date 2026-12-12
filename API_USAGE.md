# API Usage — yow-gifter-backend

Ce projet a été généré comme consommateur du Kernel Yowyob.

## Configuration requise

| Variable | Rôle |
| --- | --- |
| KERNEL_BASE_URL / NEXT_PUBLIC_API_URL / EXPO_PUBLIC_API_URL | URL publique du Kernel ou du backend proxy. |
| KERNEL_CLIENT_ID / NEXT_PUBLIC_KERNEL_CLIENT_ID / EXPO_PUBLIC_KERNEL_CLIENT_ID | Identifiant ClientApplication. |
| KERNEL_API_KEY | Secret serveur uniquement. Ne jamais exposer côté navigateur ou mobile. |
| KERNEL_TENANT_ID / NEXT_PUBLIC_KERNEL_TENANT_ID / EXPO_PUBLIC_KERNEL_TENANT_ID | Tenant cible. |


## Cores du noyau consommés

| Service | Module | Préfixe du client | Droit demandé | Endpoints |
| --- | --- | --- | --- | --- |
| auth | RT-comops-auth-core | `/api/auth` | socle (aucun droit) | 51 |
| roles | RT-comops-roles-core | `/api/roles` | socle (aucun droit) | 10 |
| administration | RT-comops-administration-core | `/api/administration` | socle (aucun droit) | 46 |
| resource | RT-comops-resource-core | `/api/resources` | `RESOURCE` | 48 |
| notification | RT-comops-notification-core | `/api/notifications` | `NOTIFICATION` | 14 |

Un droit « socle » n'est pas demandé : tout backend authentifié appelle ces endpoints.
Les clients générés acceptent un chemin relatif au préfixe (`/items`) ou un chemin complet
copié depuis la liste ci-dessous (`/api/...`).

## Endpoints par core

Extraits des contrôleurs du noyau (commit `51a08ae140ae`).

### Auth (auth)
- `GET /.well-known/oauth-authorization-server`
- `GET /.well-known/openid-configuration`
- `POST /api/auth/captcha`
- `POST /api/auth/captcha/verify`
- `POST /api/auth/change-password`
- `POST /api/auth/discover-contexts`
- `POST /api/auth/discover-sign-up-contexts`
- `POST /api/auth/email-verification/confirm`
- `POST /api/auth/email-verification/request`
- `POST /api/auth/email-verification/resend`
- `POST /api/auth/forgot-password`
- `POST /api/auth/identify`
- `POST /api/auth/identity-migration/challenge`
- `POST /api/auth/identity-migration/confirm`
- `POST /api/auth/login`
- `POST /api/auth/login/mfa/confirm`
- `POST /api/auth/logout`
- `GET /api/auth/me/memberships`
- `POST /api/auth/me/spaces`
- `DELETE /api/auth/me/spaces/{tenantId}`
- `POST /api/auth/me/spaces/{tenantId}/deletion-challenge`
- `GET /api/auth/me/workspaces`
- `POST /api/auth/mfa/confirm`
- `POST /api/auth/mfa/disable`
- `POST /api/auth/mfa/disable/challenge`
- `POST /api/auth/mfa/enable`
- `POST /api/auth/otp`
- `POST /api/auth/otp/verify`
- `POST /api/auth/password-reset/issue`
- `POST /api/auth/phone-verification/confirm`
- `POST /api/auth/phone-verification/request`
- `POST /api/auth/refresh`
- `POST /api/auth/register`
- `POST /api/auth/reset-password`
- `POST /api/auth/select-context`
- `POST /api/auth/sign-up`
- `POST /api/auth/users/{userId}/mfa-exemption`
- `POST /api/auth/users/{userId}/reset-password`
- `GET /api/users/me`
- `GET /api/users/me/applications`
- `PUT /api/users/me/avatar`
- `PUT /api/users/me/identity-onboarding`
- `PUT /api/users/me/onboarding`
- `PUT /api/users/me/plan`
- `GET /auth/reset-password`
- `POST /auth/reset-password`
- `GET /auth/verify-email`
- `POST /oauth2/introspect`
- `POST /oauth2/token`
- `GET /oauth2/userinfo`
- `POST /oauth2/userinfo`

### Roles (roles)
- `POST /api/permissions/solution`
- `GET /api/roles`
- `POST /api/roles`
- `DELETE /api/roles/{id}`
- `GET /api/roles/{id}`
- `GET /api/roles/assignments`
- `POST /api/roles/assignments`
- `DELETE /api/roles/assignments/{id}`
- `POST /api/roles/solution`
- `POST /api/roles/solution/assignments`

### Administration (administration)
- `GET /api/administration/audit`
- `GET /api/administration/governance/agencies`
- `POST /api/administration/governance/agencies/{agencyId}`
- `GET /api/administration/governance/business-actors`
- `POST /api/administration/governance/business-actors/{businessActorId}`
- `POST /api/administration/governance/business-actors/{primaryBusinessActorId}/merge/{duplicateBusinessActorId}`
- `GET /api/administration/governance/business-actors/all`
- `POST /api/administration/governance/identity-onboarding/{userId}`
- `GET /api/administration/governance/organizations`
- `POST /api/administration/governance/organizations/{organizationId}`
- `POST /api/administration/governance/organizations/{organizationId}/all`
- `GET /api/administration/governance/organizations/all`
- `POST /api/administration/operational-excellence/documents/{documentLinkId}/approve`
- `POST /api/administration/operational-excellence/organizations/{organizationId}/agencies/{agencyId}/commission-site`
- `GET /api/administration/operational-excellence/organizations/{organizationId}/agencies/{agencyId}/pilotage`
- `GET /api/administration/operational-excellence/organizations/{organizationId}/compliance`
- `POST /api/administration/operational-excellence/organizations/{organizationId}/inventory-campaigns/prepare`
- `GET /api/administration/operational-excellence/organizations/{organizationId}/pilotage`
- `GET /api/administration/operational-excellence/organizations/{organizationId}/timeline`
- `POST /api/administration/operational-excellence/resources/{resourceId}/commission`
- `POST /api/administration/operational-excellence/resources/{resourceId}/retire`
- `GET /api/administration/permissions`
- `GET /api/administration/profile-reviews`
- `POST /api/administration/profile-reviews/{reviewId}/reject`
- `POST /api/administration/profile-reviews/{reviewId}/validate`
- `GET /api/administration/profile-reviews/page`
- `GET /api/administration/profile-reviews/subjects/{subjectType}/{subjectId}`
- `GET /api/administration/role-templates`
- `GET /api/administration/roles`
- `POST /api/administration/roles`
- `DELETE /api/administration/roles/{roleId}`
- `GET /api/administration/roles/{roleId}`
- `PATCH /api/administration/roles/{roleId}`
- `POST /api/administration/roles/{roleId}/clone`
- `PUT /api/administration/roles/{roleId}/permissions`
- `POST /api/administration/roles/defaults`
- `GET /api/administration/settings/general-options`
- `PUT /api/administration/settings/general-options`
- `GET /api/administration/settings/platform-options`
- `PUT /api/administration/settings/platform-options`
- `GET /api/administration/users`
- `GET /api/administration/users/{userId}/roles`
- `POST /api/administration/users/{userId}/roles`
- `DELETE /api/administration/users/{userId}/roles/{assignmentId}`
- `GET /api/profile-review/business-actor/me`
- `GET /api/profile-review/organizations/{organizationId}`

### Resource (resource)
- `GET /api/actors/{actorId}/resources/assignments`
- `GET /api/actors/{actorId}/resources/reservations`
- `GET /api/agencies/{agencyId}/resources/assignments`
- `GET /api/agencies/{agencyId}/resources/reservations`
- `GET /api/organizations/{organizationId}/advanced-assets`
- `GET /api/organizations/{organizationId}/advanced-assets/overview`
- `GET /api/organizations/{organizationId}/agencies/{agencyId}/asset-portfolio`
- `GET /api/organizations/{organizationId}/agencies/{agencyId}/resources`
- `POST /api/organizations/{organizationId}/agencies/{agencyId}/resources`
- `GET /api/organizations/{organizationId}/agencies/{agencyId}/resources/search`
- `GET /api/organizations/{organizationId}/asset-portfolio`
- `GET /api/organizations/{organizationId}/resources`
- `POST /api/organizations/{organizationId}/resources`
- `GET /api/organizations/{organizationId}/resources/assignments`
- `GET /api/organizations/{organizationId}/resources/reservations`
- `GET /api/organizations/{organizationId}/resources/search`
- `GET /api/physical-spaces/{spaceId}/resources/assignments`
- `GET /api/physical-spaces/{spaceId}/resources/reservations`
- `GET /api/resources`
- `POST /api/resources`
- `GET /api/resources/{resourceId}`
- `GET /api/resources/{resourceId}/addresses`
- `POST /api/resources/{resourceId}/addresses`
- `DELETE /api/resources/{resourceId}/addresses/{addressId}`
- `GET /api/resources/{resourceId}/asset-profile`
- `PUT /api/resources/{resourceId}/asset-profile`
- `GET /api/resources/{resourceId}/assignments`
- `POST /api/resources/{resourceId}/assignments`
- `GET /api/resources/{resourceId}/contacts`
- `POST /api/resources/{resourceId}/contacts`
- `DELETE /api/resources/{resourceId}/contacts/{contactId}`
- `POST /api/resources/{resourceId}/dispose`
- `GET /api/resources/{resourceId}/location-observations`
- `POST /api/resources/{resourceId}/location-observations`
- `GET /api/resources/{resourceId}/maintenance`
- `POST /api/resources/{resourceId}/maintenance`
- `GET /api/resources/{resourceId}/network-observations`
- `POST /api/resources/{resourceId}/network-observations`
- `GET /api/resources/{resourceId}/reservations`
- `POST /api/resources/{resourceId}/reservations`
- `POST /api/resources/{resourceId}/reservations/{reservationId}/release`
- `POST /api/resources/{resourceId}/retire`
- `POST /api/resources/{resourceId}/unassign`
- `GET /api/resources/search`
- `GET /api/warehouses/{warehouseId}/asset-portfolio`
- `GET /api/warehouses/{warehouseId}/resources`
- `POST /api/warehouses/{warehouseId}/resources`
- `GET /api/warehouses/{warehouseId}/resources/search`

### Notification (notification)
- `GET /api/notifications/deliveries`
- `POST /api/notifications/deliveries`
- `GET /api/notifications/inbox`
- `POST /api/notifications/inbox/{deliveryId}/read`
- `POST /api/notifications/preferences`
- `GET /api/notifications/preferences/me`
- `GET /api/notifications/preferences/users/{userId}`
- `GET /api/notifications/providers`
- `POST /api/notifications/providers`
- `GET /api/notifications/reminders`
- `POST /api/notifications/reminders`
- `GET /api/notifications/templates`
- `POST /api/notifications/templates`
- `POST /api/realtime/tickets`

## Fichiers générés

- `src/main/java/com/yowyob/demo/adapter/out/kernel/KernelRestClientConfiguration.java`
- `src/main/java/com/yowyob/demo/adapter/out/kernel/AuthKernelClient.java`
- `src/main/java/com/yowyob/demo/adapter/out/kernel/RolesKernelClient.java`
- `src/main/java/com/yowyob/demo/adapter/out/kernel/AdministrationKernelClient.java`
- `src/main/java/com/yowyob/demo/adapter/out/kernel/ResourceKernelClient.java`
- `src/main/java/com/yowyob/demo/adapter/out/kernel/NotificationKernelClient.java`

## Règle importante

Les endpoints ci-dessus sont ceux du noyau au moment de la génération. Si un module change, relancer
`yowyob sync` côté initializr plutôt que de corriger cette liste à la main.
