# Calculator Plus

> **Academic team project** (Software Quality & Testing, Instituto Vianna Júnior, 2025).

A Spring Boot web app (Java, Spring Security, JPA, Thymeleaf, MySQL/H2) used as the subject of a full software-quality cycle:

- **Requirements inspection** (ad hoc and checklist-based) and final inspection report: [`entrega01/`](entrega01)
- **Test plan** for automated tests: [`entrega01 - plano de teste/`](entrega01%20-%20plano%20de%20teste)
- **Unit and integration tests** with JUnit and Spring Security Test: [`Entrega 2/CalculatorPlusProject/src/test`](Entrega%202/CalculatorPlusProject/src/test)
- **Functional UI tests** with Selenium IDE and manual test scripts: [`Entrega 2/Funcional`](Entrega%202/Funcional), [`Entrega 2/Manual`](Entrega%202/Manual)
- **CI/CD**: GitLab pipeline (build → test → deploy to staging → deploy to production) on two AWS EC2 instances: [`.gitlab-ci.yml`](Entrega%202/CalculatorPlusProject/.gitlab-ci.yml) and the step-by-step guide [`CI_CD_AWS.md`](CI_CD_AWS.md)

**My part:** the GitLab CI/CD pipeline and AWS deployment (staging and production), plus fixes to the app's home page.
