<div align="center">
  <a href="README.md"><img src="docs/assets/icon.svg" alt="Inlay" height="44"></a>
</div>

# Security Policy

## Versions that get a fix

A security fix goes to the newest release. No older version gets a fix.

## How to report a problem

Report a security problem in private. Do not open a public issue.

- Best: open a private advisory with the "Report a vulnerability" button on the
  Security tab of the repository.
- Or write to the maintainer at stivenagostingjekaj@gmail.com.

Say how to make the problem happen again, which version you used, on which
device, and what you think the effect is. You get a first answer within a few
days. The fix names you unless you ask to stay anonymous.

## What is in scope

Inlay reads files that other people can make: widget files, widget share text,
font files, pictures, and theme files. It also talks to plugin apps that other
people write. These are in scope:

- A widget file or share text that makes the app run code, read a file outside
  its own storage, use more memory than the limits in the design, or stop the
  app or the launcher each time that it starts.
- An expression in a widget that does not end, or that reads data the widget
  did not declare.
- A plugin that reads data from Inlay or from another plugin, or that a person
  did not turn on, but still sends values to a widget.
- A widget that shows private data, such as calendar events or the song that
  plays, on the lock screen against the settings of the device.
- A fault that sends data off the device. The app uses the network only for
  the optional weather source and for the update check.
- An update that installs an APK from a place other than the releases of this
  repository, or an APK with a different signing certificate.

## What is out of scope

- What a plugin does with the permissions that the person gave to that plugin.
  A plugin is a separate app.
- The weather service and its terms.
- A launcher that shows widgets in a way that Android does not specify.
- A rooted device, or a person with physical access to the unlocked device.
