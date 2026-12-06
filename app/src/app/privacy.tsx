import { router } from 'expo-router';
import type { ReactNode } from 'react';
import { Linking, StyleSheet, Text, View } from 'react-native';

import { Kicker, Ornament, Page, TopBar } from '@/components/ui';
import { colors, fonts, themed, type } from '@/theme';

/** Where people write to LAA about their information: forwarded to the owner's inbox (Cloudflare Email Routing). */
const SUPPORT_EMAIL = 'support@learnanythinganywhere.app';

/** The date at the top of the page. Change it with every change to what the page says. */
const UPDATED = '6 December 2026';

/**
 * The privacy page (issue #16), at learnanythinganywhere.app/privacy: what LAA keeps about people, why, who else handles
 * it, how long it's kept, and people's rights under UK data protection law, in plain words. The owner approved the
 * wording; the app stores and Google Play link to this address.
 *
 * Anyone can open it, signed in or not, so it loads no data. It's reached from the title page, the sign-up form and
 * Settings. **It must stay true to what the app does:** a change to what's stored, what goes to the AI services, how
 * long things are kept, or what the device keeps updates this page and `UPDATED` in the same pull request.
 */
export default function PrivacyPage() {
  return (
    <Page>
      <TopBar backLabel="Back" onBack={leave} />
      <Kicker style={styles.kicker}>Learn Anything Anywhere</Kicker>
      <Text style={styles.title} accessibilityRole="header">
        Privacy
      </Text>
      <Text style={styles.updated}>Last updated {UPDATED}</Text>
      <Text style={styles.intro}>
        Learn Anything Anywhere (LAA) writes you a textbook for whatever you want to learn. To do that, it keeps some
        information about you and your books. This page explains, in plain words, what we keep, why, who else handles
        it, and what you can ask us to do with it.
      </Text>
      <Ornament />

      <Section title="Who looks after your information">
        <P>
          LAA is run by Dan, in London, in the UK. Dan is responsible for your information: its “controller”, in the
          words of UK data protection law (the UK GDPR).
        </P>
        <P>
          Questions about your information, or about any of your rights below, go to <Email />.
        </P>
      </Section>

      <Section title="What we keep">
        <Bullets items={[
          <><B>Your account:</B> your email address, the name you give (if you give one), your password and parent PIN
            (each kept only in a scrambled form that can’t be turned back into the original), and when you confirmed
            your email.</>,
          <><B>Your reader settings:</B> the reading age, child-safe mode, topics to leave out, how links are shown, and
            when answers may be shown.</>,
          <><B>Your books:</B> each book’s topic, how familiar you said you were with it, your answers in the preface and
            your mission, the lessons written for you and their sources, what you’ve learned, your practice answers with
            the tutor’s feedback and the hints you’ve seen, and your chats with your tutor.</>,
          <><B>A record of each AI request:</B> which job it was, when, how long it took, roughly what it cost, and
            whether it worked. It never includes what you or the AI wrote. We use it to keep LAA within its daily
            spending limits.</>,
        ]} />
        <P>
          After a failed sign-in, we remember your network address (IP address) for 15 minutes, to slow down anyone
          guessing passwords. It’s held in memory only and never saved. We don’t keep logs of your visits, and there
          are no ads, analytics or tracking of any kind.
        </P>
      </Section>

      <Section title="Why we use it">
        <Bullets items={[
          <><B>To run LAA for you:</B> your account, writing your books, your tutor, and the emails that confirm your
            address or reset your password. It’s what you sign up for, so UK law calls it performing our contract with
            you.</>,
          <><B>To keep LAA safe and working:</B> checking what’s typed and written for safety, limiting repeated failed
            sign-ins, keeping backups, and keeping AI costs within limits. UK law calls these our legitimate interests,
            and none of them outweigh your rights.</>,
        ]} />
        <P>
          We only email you about your account, never newsletters or marketing. We never sell your information.
        </P>
      </Section>

      <Section title="The AI services that write your lessons">
        <P>
          LAA uses AI services from other companies to write your lessons, reply to you in the preface and the tutor
          chat, grade your practice, and check that everything is safe to show you. For each job, we send them what it
          needs: what you type, your mission and what you’ve learned so far, parts of your book, and your reader
          settings (such as the reading age you chose). We don’t send your email address or your name with it.
        </P>
        <P>
          We only use AI services on terms where they don’t use your information to train their AI. They may keep it
          for up to 30 days to check for misuse, and then delete it.
        </P>
      </Section>

      <Section title="Who else handles it">
        <Bullets items={[
          <><B>Hetzner</B> runs the servers LAA lives on, in Germany. Your information is stored there.</>,
          <><B>Cloudflare</B> looks after LAA’s web address and sends our emails, so it handles your email address when
            we write to you, and the emails you send to support.</>,
          <><B>The AI services</B> described above.</>,
        ]} />
        <P>Each of them handles your information only to do this work for us.</P>
      </Section>

      <Section title="Outside the UK">
        <P>
          Your information is stored in Germany, which UK law treats as protecting it as well as the UK does. Some of
          the companies above are based in the United States. When your information goes there, it’s covered by the
          safeguards UK law requires for sending information abroad, such as the UK’s approved contract terms.
        </P>
      </Section>

      <Section title="How long we keep it">
        <Bullets items={[
          <><B>Your account and books:</B> for as long as you have your account.</>,
          <><B>When your account is deleted,</B> everything in it goes too. The records of AI requests stay for our
            cost totals, with nothing left that links them to you.</>,
          <><B>Backups:</B> the database is backed up every night. Copies are kept for 7 days on the server, and for up
            to 30 days on a computer Dan keeps in the UK, so anything deleted is gone from every backup within 30
            days.</>,
          <><B>Links we email you</B> stop working after 24 hours (confirming your email) or 30 minutes (resetting your
            password).</>,
        ]} />
      </Section>

      <Section title="On your device">
        <P>
          LAA doesn’t use cookies. Your browser or phone keeps your sign-in, so you stay signed in, and your display
          choices (covers or spines, light or dark). Signing out removes your sign-in from the device.
        </P>
      </Section>

      <Section title="Your rights">
        <P>Under UK data protection law, you can ask us to:</P>
        <Bullets items={[
          'give you a copy of your information;',
          'correct anything that’s wrong;',
          'delete your information;',
          'stop or limit how we use it, or object to it;',
          'give you your information in a common format, to take elsewhere.',
        ]} />
        <P>
          Email <Email /> from the address on your account, and we’ll reply within one month.
        </P>
        <P>
          <B>Deleting your account:</B> for now, email us, and we’ll delete your account and everything in it within
          30 days. A button to do it yourself in Settings is on its way.
        </P>
        <P>
          If you’re unhappy with how we’ve handled your information, please tell us first. You can also complain to the
          Information Commissioner’s Office (ICO), the UK’s data protection regulator, at{' '}
          <ExternalLink url="https://ico.org.uk/make-a-complaint/">ico.org.uk/make-a-complaint</ExternalLink>.
        </P>
      </Section>

      <Section title="Keeping it safe">
        <P>
          Everything between your device and LAA travels encrypted. Passwords and PINs are kept only in a scrambled
          form. The server only lets in administrators with a secure key, and only Dan has one.
        </P>
      </Section>

      <Section title="Changes to this page">
        <P>
          When something changes, we’ll update this page and the date at the top. If it’s a change that matters to you,
          we’ll tell you in the app or by email first.
        </P>
      </Section>
    </Page>
  );
}

/**
 * Back where the reader came from. Opened straight from its address, there's nowhere to go back to, so it goes to the
 * title page, which sends a signed-in reader on to the library.
 */
function leave() {
  if (router.canGoBack()) router.back();
  else router.replace('/');
}

/** One part of the page: a heading, then its paragraphs and lists. */
function Section({ title, children }: { title: string; children: ReactNode }) {
  return (
    <View style={styles.section}>
      <Text style={styles.h2} accessibilityRole="header">
        {title}
      </Text>
      {children}
    </View>
  );
}

/** A paragraph of the page. */
function P({ children }: { children: ReactNode }) {
  return <Text style={styles.body}>{children}</Text>;
}

/** Bold words leading a point. */
function B({ children }: { children: ReactNode }) {
  return <Text style={styles.bold}>{children}</Text>;
}

/** A bulleted list; each item is text, possibly with bold or links inside. */
function Bullets({ items }: { items: ReactNode[] }) {
  return (
    <View style={styles.list}>
      {items.map((item, i) => (
        <View key={i} style={styles.item}>
          <Text style={[styles.body, styles.marker]} aria-hidden>•</Text>
          <Text style={[styles.body, styles.itemText]}>{item}</Text>
        </View>
      ))}
    </View>
  );
}

/** The support address, opening the reader's email app. */
function Email() {
  return <ExternalLink url={`mailto:${SUPPORT_EMAIL}`}>{SUPPORT_EMAIL}</ExternalLink>;
}

/** A link out of the app (an email address, or another website), opened by the browser or phone. */
function ExternalLink({ url, children }: { url: string; children: string }) {
  return (
    <Text style={styles.link} accessibilityRole="link" onPress={() => void Linking.openURL(url)}>
      {children}
    </Text>
  );
}

const styles = themed(() => StyleSheet.create({
  kicker: { marginTop: 8 },
  title: { ...type.h1, marginTop: 8 },
  updated: { ...type.meta, marginTop: 6, marginBottom: 16 },
  intro: { ...type.body, color: colors.muted },
  section: { marginTop: 28 },
  h2: { ...type.h2, marginBottom: 10 },
  body: { ...type.body, marginBottom: 12 },
  bold: { fontFamily: fonts.serifSemiBold },
  list: { marginBottom: 4 },
  item: { flexDirection: 'row' },
  marker: { width: 20, marginBottom: 0 },
  itemText: { flex: 1, marginBottom: 10 },
  link: { color: colors.accent, textDecorationLine: 'underline' },
}));
