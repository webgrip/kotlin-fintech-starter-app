# Pull Request Template

## Description

Please include a summary of the changes and why they are needed.

- **What does this PR do?**
- **Why are these changes needed?**
- **Are there any breaking changes?**

## Type of Change

- [ ] Bug fix (non-breaking change which fixes an issue)
- [ ] New feature (non-breaking change which adds functionality)
- [ ] Breaking change (fix or feature that would cause existing functionality to change)
- [ ] Dependency update
- [ ] Documentation update
- [ ] Performance improvement
- [ ] Test addition or improvement

## Related Issues

Closes #(issue number)

## Testing

Describe the testing you've done to ensure the changes work correctly:

- [ ] New tests added
- [ ] Existing tests pass
- [ ] Manual testing completed
- [ ] Locally verified with `./gradlew clean qualityCheck :shared:jvmTest :server:test :composeApp:compileKotlinJvm --no-daemon`

## Checklist

- [ ] Code follows the project's style guidelines (Ktlint, Detekt)
- [ ] Self-review completed
- [ ] Comments added for complex logic
- [ ] Documentation updated (if applicable)
- [ ] No secrets or credentials added to the repository
- [ ] Commits are atomic and well-describe

## Screenshots (if applicable)

If this PR includes UI changes, please add screenshots or GIFs showing the changes.

## Performance Impact

- [ ] No performance impact
- [ ] Performance improvement (describe below)
- [ ] Potential performance impact (describe mitigation below)

Description:

## Security Considerations

- [ ] No security impact
- [ ] Security improvement (describe below)
- [ ] Potential security concern (describe mitigation below)

Description:

## Additional Notes

Any additional information that reviewers should know.
