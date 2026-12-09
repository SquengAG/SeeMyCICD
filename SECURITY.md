# Security policy

SeeMyCICD is a demo and teaching project, so most problems can be discussed in the open. One kind
can't.

## The apps: public issues are fine

The apps have no accounts and no secrets, and they store no personal data. They read GitHub's
public API, without signing in. A security problem in the apps themselves puts nobody at risk
by being public, so please
[open an issue](https://github.com/SquengAG/SeeMyCICD/issues/new).

## The pipeline: report privately

The workflows in `.github/` build, sign and upload the apps to Google Play and the App Store, and
the repository holds the secrets they need for that. Please **don't** open a public issue for
anything that could:

- let a pull request, a fork or a dependency reach those secrets
- change what gets built, signed or uploaded
- skip the approval before production

Until it's fixed, a public report would show anyone how to ship a tampered app to real devices.
Report it through GitHub instead: the repository's *Security* tab → *Report a vulnerability*. Only
the maintainers at Squeng AG see the report, and the discussion stays private until a fix is
out. If you're not sure which kind you've found, report it privately.

We acknowledge a private report within 28 days. Once a fix is out, we agree with you on when and
how the vulnerability is disclosed, and we credit you in the security advisory unless you'd
rather we didn't.

What helps us most:

- what is affected
- how to reproduce it
- what an attacker could achieve with it

## Supported versions

The newest version in Google Play and in the App Store, and the `main` branch. Older builds don't
get fixes; the stores update them.

## Out of scope

The security of GitHub, Google Play and the App Store themselves, and networks that intercept
HTTPS (the app then shows the certificate error, as it should).
