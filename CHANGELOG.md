# Changelog

## [0.6.0](https://github.com/crraay/ai-for-developers-project-387/compare/v0.5.0...v0.6.0) (2026-12-30)


### Features

* **host:** add blackout persistence and CRUD API ([fa85134](https://github.com/crraay/ai-for-developers-project-387/commit/fa8513432c4bf7fb91ca21ca39257f7a3700e01f))
* **host:** add blackout persistence and CRUD API ([35ff12d](https://github.com/crraay/ai-for-developers-project-387/commit/35ff12d24ff460a87bfed01116e3469fc8b5c961)), closes [#10](https://github.com/crraay/ai-for-developers-project-387/issues/10) [#11](https://github.com/crraay/ai-for-developers-project-387/issues/11)

## [0.5.0](https://github.com/crraay/ai-for-developers-project-387/compare/v0.4.1...v0.5.0) (2026-11-17)


### Features

* **host:** manage recurring availability windows ([9761d99](https://github.com/crraay/ai-for-developers-project-387/commit/9761d99f258986b259f102a2f5c7ece457b9a449))
* **host:** manage recurring availability windows ([24b0159](https://github.com/crraay/ai-for-developers-project-387/commit/24b015990de7f91f37bd2bab1b0d94867f85bf39)), closes [#49](https://github.com/crraay/ai-for-developers-project-387/issues/49) [#50](https://github.com/crraay/ai-for-developers-project-387/issues/50) [#51](https://github.com/crraay/ai-for-developers-project-387/issues/51) [#52](https://github.com/crraay/ai-for-developers-project-387/issues/52) [#53](https://github.com/crraay/ai-for-developers-project-387/issues/53)


### Bug Fixes

* **agent:** address the gate PR review findings ([a806148](https://github.com/crraay/ai-for-developers-project-387/commit/a8061481f06a417cb613c8d00f9be22ea3477ce5)), closes [#47](https://github.com/crraay/ai-for-developers-project-387/issues/47)
* **agent:** bind triage writes to the event issue ([f05499d](https://github.com/crraay/ai-for-developers-project-387/commit/f05499d936818020570bc671ff926d47741a851e)), closes [#47](https://github.com/crraay/ai-for-developers-project-387/issues/47)
* **agent:** close the second review round ([8de4d95](https://github.com/crraay/ai-for-developers-project-387/commit/8de4d95850251ebccce53ee860c6735568e24cad)), closes [#47](https://github.com/crraay/ai-for-developers-project-387/issues/47)
* **agent:** do not report superseded reviews and keep one reason code ([eb12df3](https://github.com/crraay/ai-for-developers-project-387/commit/eb12df323b6334dc9da054c8e682f10faeb481e8)), closes [#47](https://github.com/crraay/ai-for-developers-project-387/issues/47)
* **agent:** harden the PR title normaliser ([f614bf5](https://github.com/crraay/ai-for-developers-project-387/commit/f614bf5af0a1bc66beee772f39972e2289cf6ee7)), closes [#55](https://github.com/crraay/ai-for-developers-project-387/issues/55)
* **agent:** let refusal comments post on pull requests ([58f1a88](https://github.com/crraay/ai-for-developers-project-387/commit/58f1a88cddfa9c7efb3e2df54aa80f6e2f0e2e42))
* **agent:** let refusal comments post on pull requests ([a00a877](https://github.com/crraay/ai-for-developers-project-387/commit/a00a877a3bbeb5252c8bcd02718308f892688423)), closes [#65](https://github.com/crraay/ai-for-developers-project-387/issues/65)
* **agent:** pick the newest PR title subject ([2356c6c](https://github.com/crraay/ai-for-developers-project-387/commit/2356c6c69847c5c26b8006199d6b662532c4979e)), closes [#55](https://github.com/crraay/ai-for-developers-project-387/issues/55)
* **audit:** gate the agent and align the text guards ([39f1fed](https://github.com/crraay/ai-for-developers-project-387/commit/39f1fedcfe0e0bb3606bf850d96f3dbc53da1884)), closes [#57](https://github.com/crraay/ai-for-developers-project-387/issues/57)
* **audit:** keep the report issue lookup label-scoped ([e1f3fd1](https://github.com/crraay/ai-for-developers-project-387/commit/e1f3fd107c65249164e21db0394de331bcd784a9)), closes [#57](https://github.com/crraay/ai-for-developers-project-387/issues/57)
* **audit:** pin the report issue and harden the prompt ([f411fdf](https://github.com/crraay/ai-for-developers-project-387/commit/f411fdfd94665b1b986a1266fd4f161743a9bbfa)), closes [#57](https://github.com/crraay/ai-for-developers-project-387/issues/57)
* **ci:** migrate triage off the flaky opencode action ([1c8a24b](https://github.com/crraay/ai-for-developers-project-387/commit/1c8a24b152ac8d19bac130a8bbdca3c1fecb8d01))
* **ci:** migrate triage off the flaky opencode action ([2e8d797](https://github.com/crraay/ai-for-developers-project-387/commit/2e8d79734a173b84429193bf54b931b7ee872a23)), closes [#40](https://github.com/crraay/ai-for-developers-project-387/issues/40)
* **ci:** run the required title check on every PR head ([0849e2b](https://github.com/crraay/ai-for-developers-project-387/commit/0849e2be26970e2a242c6ba1efd423dff618fdd0))
* **host:** close delete dialog after a successful delete ([ed35af2](https://github.com/crraay/ai-for-developers-project-387/commit/ed35af293f7902d8316f667ef7bbb3520e2f1573)), closes [#49](https://github.com/crraay/ai-for-developers-project-387/issues/49)

## [0.4.1](https://github.com/crraay/ai-for-developers-project-387/compare/v0.4.0...v0.4.1) (2026-11-15)


### Bug Fixes

* **deploy:** deploy the workflow's selected branch via commitId ([2c2455a](https://github.com/crraay/ai-for-developers-project-387/commit/2c2455ab82ec940215baacd6487e1166994c3e69))
* **deploy:** deploy the workflow's selected branch via commitId ([9677ff2](https://github.com/crraay/ai-for-developers-project-387/commit/9677ff2f99c4706144c52eb1d2b075109753cc5f)), closes [#20](https://github.com/crraay/ai-for-developers-project-387/issues/20)

## [0.4.0](https://github.com/crraay/ai-for-developers-project-386/compare/v0.3.0...v0.4.0) (2026-11-15)


### Features

* **frontend:** replace Angular with React and Vite ([7fd51ed](https://github.com/crraay/ai-for-developers-project-386/commit/7fd51eda5d5a68351615d15ff1d6ef78a12b05f0))


### Bug Fixes

* **backend:** hide referenced booking types on delete ([b810424](https://github.com/crraay/ai-for-developers-project-386/commit/b8104249ad388b1d6a646f16519de78b2c785e82))
* **backend:** reject sub-second slot offsets in grid validation ([6bd1753](https://github.com/crraay/ai-for-developers-project-386/commit/6bd17533d5544aaea31c818cace9046f37dc0b09))
* **backend:** reject sub-second slot offsets in grid validation ([c6a2359](https://github.com/crraay/ai-for-developers-project-386/commit/c6a23595da204eda29b59971b72cc37f02313031)), closes [#47](https://github.com/crraay/ai-for-developers-project-386/issues/47)
* **ci:** keep release-please running on the default branch ([da9cb31](https://github.com/crraay/ai-for-developers-project-386/commit/da9cb311e01988b94cbde36878e3411300b0251d))
* **ci:** keep release-please running on the default branch ([3073e47](https://github.com/crraay/ai-for-developers-project-386/commit/3073e4795acc8dc6470b5ee2d9765c1d28fa7c3d)), closes [#46](https://github.com/crraay/ai-for-developers-project-386/issues/46)

## [0.3.0](https://github.com/crraay/ai-for-developers-project-386/compare/v0.2.0...v0.3.0) (2026-11-13)


### Features

* **backend:** derive booking duration from a chosen booking type ([23c1fae](https://github.com/crraay/ai-for-developers-project-386/commit/23c1fae096389946eb6522546f1e09f8b6bea81a))
* **backend:** resolve the picked slot day in the guest's timezone ([06b2273](https://github.com/crraay/ai-for-developers-project-386/commit/06b2273832a517e19cdcd16d93ca68c638364921)), closes [#1](https://github.com/crraay/ai-for-developers-project-386/issues/1)
* deploy to Render through a manual GitHub workflow ([1731949](https://github.com/crraay/ai-for-developers-project-386/commit/1731949975cf0bf2a7d98306cea283cf8c0d7715))
* **frontend:** host can manage booking types and guest picks one ([cb61b46](https://github.com/crraay/ai-for-developers-project-386/commit/cb61b465ed5a54286dc7ad5fecfedcd1db5d54f5))
* **frontend:** keep host tables scrollable and explain invalid emails ([173e2e1](https://github.com/crraay/ai-for-developers-project-386/commit/173e2e168af79ea614f6889ed8f1a3cde03725ca))
* **frontend:** send the browser timezone and open on the guest's today ([e5781b3](https://github.com/crraay/ai-for-developers-project-386/commit/e5781b3be0582697a0ff1a2df66889442ba3ed0a)), closes [#1](https://github.com/crraay/ai-for-developers-project-386/issues/1)
* make the 14-day booking window include today ([44a9de3](https://github.com/crraay/ai-for-developers-project-386/commit/44a9de3ec60c28a69fc47f6514164a60d4390382))
* narrow the booking horizon from 90 days to 14 days ([b8da138](https://github.com/crraay/ai-for-developers-project-386/commit/b8da138763f627643661f3e6dd4cbff449025c51))
* one 14-calendar-day booking window across UI and server ([4499a18](https://github.com/crraay/ai-for-developers-project-386/commit/4499a189465595938400a3ac402f706ab539422d)), closes [#29](https://github.com/crraay/ai-for-developers-project-386/issues/29)
* serve frontend and backend from a root image on $PORT ([23537d8](https://github.com/crraay/ai-for-developers-project-386/commit/23537d8883f33e4a13606285fbf23ce77361e684))
* typespec contract source, 201 assertion, browser test ([1150819](https://github.com/crraay/ai-for-developers-project-386/commit/1150819cdb79c8aeb7a920deb543dcf711c06875))
* widen allowed durations to 15/30/60 and test partial overlaps ([53f5ed8](https://github.com/crraay/ai-for-developers-project-386/commit/53f5ed82ae0dc87a7cb4aff5a00cd2d10ab8aec9))


### Bug Fixes

* address the follow-up review findings ([ba026aa](https://github.com/crraay/ai-for-developers-project-386/commit/ba026aabfb7dc980119ab66ba04ef83c84fb6d5f))
* address the two-axis review findings ([dc94ada](https://github.com/crraay/ai-for-developers-project-386/commit/dc94ada1e899915684f85bbb7de67875c56c6b11)), closes [#1](https://github.com/crraay/ai-for-developers-project-386/issues/1) [#38](https://github.com/crraay/ai-for-developers-project-386/issues/38)
* **backend:** reject partially overlapping bookings in the database ([435efb2](https://github.com/crraay/ai-for-developers-project-386/commit/435efb26c38b27e082e2ce644f1d2b504a426e09)), closes [#31](https://github.com/crraay/ai-for-developers-project-386/issues/31)
* **backend:** validate type duration against the 5-240 range ([5b78b98](https://github.com/crraay/ai-for-developers-project-386/commit/5b78b986f8e0fccfe5a0090d50ce9aa2a2d1ed15)), closes [#28](https://github.com/crraay/ai-for-developers-project-386/issues/28)
* **frontend:** refuse to submit a booking without a chosen type ([84a93d2](https://github.com/crraay/ai-for-developers-project-386/commit/84a93d2cf5a26206fc3d8c51e443912bb2eb32bd)), closes [#28](https://github.com/crraay/ai-for-developers-project-386/issues/28)
* id-specific 404 description and robust e2e teardown ([783f28d](https://github.com/crraay/ai-for-developers-project-386/commit/783f28d5f9498d49d7ab73f7336b36bee20a9c8c)), closes [#32](https://github.com/crraay/ai-for-developers-project-386/issues/32)
* **smoke:** book by bookingTypeId instead of the retired durationMinutes ([2f413f8](https://github.com/crraay/ai-for-developers-project-386/commit/2f413f8578f3602bf64c8c0369e6c2954cbbc9d7)), closes [#28](https://github.com/crraay/ai-for-developers-project-386/issues/28)
* **smoke:** clarify cache-mount mode in backend Dockerfile ([7817630](https://github.com/crraay/ai-for-developers-project-386/commit/781763003d548e832d750d252cb6bf102594a074))
* **smoke:** persist gradle cache across CI runs ([5bb7e8e](https://github.com/crraay/ai-for-developers-project-386/commit/5bb7e8ea3f2919d86001bd976460831426f25bf5))
* **smoke:** persist gradle cache across CI runs ([fc50944](https://github.com/crraay/ai-for-developers-project-386/commit/fc509443e851345c2bed5def321babe365fd967e))

## [0.2.0](https://github.com/crraay/ai-for-developers-project-386/compare/v0.1.0...v0.2.0) (2026-11-08)


### Features

* **backend:** book slots over seeded weekday availability ([fa963d4](https://github.com/crraay/ai-for-developers-project-386/commit/fa963d441e43e5c405d0c3ddc69468fad088578b))
* **backend:** generate OpenAPI spec at compile time and export to openapi/api.yml ([246c986](https://github.com/crraay/ai-for-developers-project-386/commit/246c9863ce720ceb20ff2e6ffd7b29845521eb62))
* **frontend:** generate typed API client from openapi/api.yml via ng-openapi-gen ([5c75f4b](https://github.com/crraay/ai-for-developers-project-386/commit/5c75f4b981f66342fe8d0d9c23142dcf33d6af23))
* **frontend:** guest booking pages on the typed API client ([2a425e6](https://github.com/crraay/ai-for-developers-project-386/commit/2a425e62e8410127695aaf811b5662af5677b669))
* **frontend:** introduction landing page at the root route ([a2d10c1](https://github.com/crraay/ai-for-developers-project-386/commit/a2d10c1ffd70018fd2b5d9d90fb1841e6c4ed4b2))
* **host-view:** list upcoming bookings with host cancel and filter bubbles ([175a733](https://github.com/crraay/ai-for-developers-project-386/commit/175a73341178ac04b2c38a3b32144bb4c773b5ce))
* **release:** adopt release-please pinned at v0.1.0 ([d46fb17](https://github.com/crraay/ai-for-developers-project-386/commit/d46fb179b4e12c51441bdb1929508e2deccd8915))
* **release:** adopt release-please with v0.1.0 start and lint PR titles ([3a2401e](https://github.com/crraay/ai-for-developers-project-386/commit/3a2401e83dbdfda148cd7f68e926f7a6ad482ace))
* scaffold project skeleton (Angular 22 + Micronaut 5/Java 25 + PostgreSQL) ([f50bc6d](https://github.com/crraay/ai-for-developers-project-386/commit/f50bc6dbaa5eca55832541008fa165e6f797197c))


### Bug Fixes

* **check:** regenerate the OpenAPI spec clean-room ([4787ca0](https://github.com/crraay/ai-for-developers-project-386/commit/4787ca0fa724aebe9c622e2ce977dcf7517ddb01))
* executable bit on gradlew ([5e7ecdb](https://github.com/crraay/ai-for-developers-project-386/commit/5e7ecdb51947e3e533a38b6ea7e26edbfd7f0f17))
* **frontend:** restore the angular HTML parser override in .prettierrc ([3d189b6](https://github.com/crraay/ai-for-developers-project-386/commit/3d189b6da42417d84b692716828d937a68e07d91))
* keep betterleaks off the gitignored Gradle cache ([3877f2e](https://github.com/crraay/ai-for-developers-project-386/commit/3877f2e1cdb98a427f034e842f768c28d0d624ed))
* pin LF line endings for committed generated files ([ec9a7a6](https://github.com/crraay/ai-for-developers-project-386/commit/ec9a7a6ae110a0daaf131783855896e7aaa2e375))
* single-line smoke scripts ([95f6329](https://github.com/crraay/ai-for-developers-project-386/commit/95f632935c137329c44d64b67d46a0370b16d55f))
* **smoke:** survive days whose slots response is empty ([1370cfe](https://github.com/crraay/ai-for-developers-project-386/commit/1370cfee1015dc2bf16721dc19dd2b0059755d7c))

## Changelog
