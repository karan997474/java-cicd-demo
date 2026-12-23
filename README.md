# java-cicd-demo
My first CI/CD pipeline with Jenkins

## How it works

A small Java web app. When a change is merged into `main`, Jenkins runs these steps:

| Step | What it does | Tool |
|---|---|---|
| Build | Compiles the code | Maven |
| Test | Runs the unit tests | JUnit |
| Code Analysis | Scans the code and test coverage | SonarQube, JaCoCo |
| Quality Gate | Stops the pipeline if the code is not good enough | SonarQube |
| Package | Makes the jar file | Maven |
| Publish to Nexus | Stores the jar with its own version number | Nexus |
| Deploy to Staging | Installs the jar as a practice copy on an EC2 server | Ansible |
| Integration Test | Opens the practice copy and checks its pages | Ansible |
| Approve Production | Waits for a person to approve or reject the release | Jenkins |
| Deploy to Production | Puts the same jar live and checks that it is healthy | Ansible |

- Slack gets a message when a build needs approval and when it finishes.
- Every night, Jenkins runs the checks again without publishing or deploying.
- `main` is protected, so changes go through a pull request.
