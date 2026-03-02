# Development Version and Branch Handling

This document describes the branching strategy, version numbering, and CI/CD workflows used by this project. The approach is based on [GitFlow](https://www.atlassian.com/git/tutorials/comparing-workflows/gitflow-workflow), adapted for GitHub Actions.

## Branches

The repository uses several branch types, each serving a distinct purpose in the development lifecycle:

```mermaid
gitGraph
    commit id: "initial"
    branch develop
    checkout develop
    commit id: "dev-1"
    branch feature/JNG-1
    commit id: "feat-1a"
    commit id: "feat-1b"
    checkout develop
    merge feature/JNG-1 id: "merge-feat-1"
    branch feature/JNG-2
    commit id: "feat-2a"
    checkout develop
    merge feature/JNG-2 id: "merge-feat-2"
    branch release/1.0-beta1
    commit id: "rc-1"
    branch bugfix/JNG-4
    commit id: "fix-4"
    checkout release/1.0-beta1
    merge bugfix/JNG-4 id: "merge-fix-4"
    checkout develop
    merge release/1.0-beta1 id: "merge-release"
    checkout master
    merge release/1.0-beta1 id: "release-1.0"
    branch hotfix/JNG-6
    commit id: "hotfix-6"
    checkout master
    merge hotfix/JNG-6 id: "merge-hotfix"
    checkout develop
    merge hotfix/JNG-6 id: "merge-hotfix-dev"
```

| Branch Pattern | Base Branch | Purpose |
|----------------|-------------|---------|
| `develop` | — | Main development branch containing the latest sources for the current active version |
| `feature/JNG-NUMBER_summary` | `develop` | New features to be included in the next release |
| `(release/)X.Y-betaN` | `develop` | Release candidates being tested before merging to master. The `release/` prefix is reserved for CI. |
| `bugfix/JNG-NUMBER_summary` | release branch | Fixes applied during release testing. Must be propagated to develop and newer releases. |
| `support/JNG-NUMBER_summary` | release branch | Minor enhancements for a previous release. Merged back to the release branch when shipped. |
| `master` | — | Contains the latest released (production) sources |
| `hotfix/JNG-NUMBER_summary` | `master` | Emergency fixes applied to both master and develop |

## Version Numbers

Versions follow semantic versioning with these rules:

| Event | Version Change |
|-------|---------------|
| Start a `feature/` branch | No change — inherits from develop |
| Start a release branch from develop | Increment 2nd number on develop |
| Start a `bugfix/` branch | No change — fixes go into the release branch |
| Start a `support/` branch | Increment 3rd number |
| Start a `hotfix/` branch | Increment 4th number |

## GitHub Actions Workflows

The CI/CD pipeline consists of four interconnected workflows:

```mermaid
flowchart TD
    subgraph Triggers
        PUSH_DEV[Push on develop]
        PR[PR on develop / master /<br/>increment/* / release/*]
        PUSH_MASTER[Push on master]
        TAG_MERGE[Push on merge-pr/* tag]
        MANUAL[Manual trigger<br/>with version]
    end

    subgraph build.yml
        B_VERSION{Branch type?}
        B_SET_REL[Set version from POM<br/>without -SNAPSHOT]
        B_SET_DEV[Set version<br/>major.minor.qualifier.date_commitId_branch]
        B_BUILD[Build and deploy to nexus]
        B_TAG[Create git tag v_version_]
        B_MERGE_TAG{increment/* or<br/>release/*?}
        B_CREATE_MERGE[Create merge-pr/_version_ tag]
        B_DEVELOP{develop?}
        B_CHANGELOG[Build changelog]
        B_RELEASE[Create GitHub prerelease]
    end

    subgraph merge-pr-tagged.yml
        M_GET[Get version from tag]
        M_FORMAT{Version format?}
        M_MERGE_MASTER[Merge PR to master]
        M_SQUASH_DEV[Squash PR to develop]
        M_DELETE[Delete merge-pr tag]
    end

    subgraph create-release-on-master.yml
        C_VERSION[Get version from tag]
        C_CHANGELOG[Build changelog]
        C_RELEASE[Create GitHub release]
    end

    subgraph release.yml
        R_VERSION{Given version?}
        R_AUTO[Use POM version<br/>without -SNAPSHOT]
        R_MANUAL[Use given version]
        R_NEXT[Set next version<br/>qualifier + 1]
        R_PR_MASTER[Create PR on master<br/>with release version]
        R_PR_DEV[Create PR on develop<br/>with next version]
    end

    PUSH_DEV --> B_VERSION
    PR --> B_VERSION
    B_VERSION -->|master, release/*| B_SET_REL
    B_VERSION -->|develop, increment/*| B_SET_DEV
    B_SET_REL --> B_BUILD
    B_SET_DEV --> B_BUILD
    B_BUILD --> B_TAG
    B_TAG --> B_MERGE_TAG
    B_MERGE_TAG -->|yes| B_CREATE_MERGE
    B_CREATE_MERGE -.->|triggers| M_GET
    B_MERGE_TAG -->|no| B_DEVELOP
    B_DEVELOP -->|yes| B_CHANGELOG
    B_CHANGELOG --> B_RELEASE

    TAG_MERGE --> M_GET
    M_GET --> M_FORMAT
    M_FORMAT -->|major.minor.qualifier| M_MERGE_MASTER
    M_FORMAT -->|other| M_SQUASH_DEV
    M_MERGE_MASTER --> M_DELETE
    M_SQUASH_DEV --> M_DELETE
    M_MERGE_MASTER -.->|triggers| C_VERSION

    PUSH_MASTER --> C_VERSION
    C_VERSION --> C_CHANGELOG
    C_CHANGELOG --> C_RELEASE

    MANUAL --> R_VERSION
    R_VERSION -->|auto| R_AUTO
    R_VERSION -->|specific| R_MANUAL
    R_AUTO --> R_NEXT
    R_MANUAL --> R_NEXT
    R_NEXT --> R_PR_MASTER
    R_NEXT --> R_PR_DEV
    R_PR_MASTER -.->|triggers| B_VERSION
    R_PR_DEV -.->|triggers| B_VERSION
```

### build.yml

Triggered by pushes to `develop` and pull requests targeting `develop`, `master`, `increment/*`, or `release/*` branches.

1. **Version computation**: For `master`/`release/*` branches, uses the POM version without `-SNAPSHOT`. For `develop`/`increment/*` branches, appends `date_commitId_branchName` to the base version.
2. **Build and deploy**: Runs the full Maven build and deploys artifacts to nexus.
3. **Tagging**: Creates a git tag `v<version>`.
4. **Merge trigger**: For `increment/*` and `release/*` branches, creates a `merge-pr/<version>` tag that triggers the merge workflow.
5. **GitHub release**: For `develop` builds, creates a prerelease with a generated changelog.

### merge-pr-tagged.yml

Triggered when a `merge-pr/*` tag is pushed.

- If the version is in `major.minor.qualifier` format (a release): merges the PR to `master`
- Otherwise: squashes the PR to `develop`
- Always deletes the `merge-pr/*` tag after processing

### create-release-on-master.yml

Triggered by pushes to `master`. Generates a changelog and creates a final GitHub release.

### release.yml

Manually triggered with an optional version parameter:

- `auto`: Uses the current POM version without `-SNAPSHOT`
- Any `major.minor.qualifier` value: Uses that specific version

Creates two pull requests:
1. To `master` with the release version
2. To `develop` with the next version (qualifier incremented by 1)

## Development Rules

> **Important:** There is no commit without a ticket number. Every pull request and commit must reference a `JNG-xxx` JIRA ticket.

Issue tracking: [BlackBelt JIRA](https://blackbelt.atlassian.net/jira/dashboards)
