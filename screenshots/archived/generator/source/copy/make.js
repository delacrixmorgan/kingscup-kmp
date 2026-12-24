// Turns one language's text into the sets. '|' is the line break in a headline, and what follows it is yellow.
// `name` is the app's name, where it has its own. `join` is what goes between those lines when the text is on one line. `tablet` is subs[4] for tablets.
// `decks` is the made-up content in the captures: two deck names, and the name and text of a rule.
module.exports = ({ name = 'KING’S CUP', shots, drinks, subs, tablet, downloads, join = ' ' }) => {
  const two = (t) => t.replace(/&/g, '&amp;').replace(/^(.*)\|(.*)$/, '$1<br><em>$2</em>');
  const all = [name, ...shots.map(two)], first = drinks.replace('|', join);
  return {
    panorama: { shots: all, subs: [first, ...subs], downloads, feature: two(drinks) },
    tablet: { shots: all, subs: [first, ...subs.map((s, i) => i === 3 ? tablet : s)], downloads },
  };
};
