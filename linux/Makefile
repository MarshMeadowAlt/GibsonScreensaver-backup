CC ?= cc
CFLAGS ?= -O2 -Wall -Wextra
LDLIBS = -lGL -lX11 -lm

gibson_screensaver: gibson_screensaver.c
	$(CC) $(CFLAGS) -o $@ $< $(LDLIBS)

install: gibson_screensaver
	install -Dm755 gibson_screensaver $(DESTDIR)/usr/lib/xscreensaver/gibson_screensaver
	install -Dm644 gibson_screensaver.xml $(DESTDIR)/usr/share/xscreensaver/config/gibson_screensaver.xml

clean:
	rm -f gibson_screensaver
.PHONY: install clean
