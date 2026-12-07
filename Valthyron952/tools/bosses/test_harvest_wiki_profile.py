import importlib.util
from pathlib import Path
import unittest

spec = importlib.util.spec_from_file_location('harvest', Path(__file__).with_name('harvest_wiki_profile.py'))
harvest = importlib.util.module_from_spec(spec)
spec.loader.exec_module(harvest)

class HarvestTests(unittest.TestCase):
    def response(self, text):
        return {'query': {'pages': [{'title':'Fixture', 'revisions':[{'revid':7, 'slots':{'main':{'content':text}}}]}]}}
    def test_nested_markup_does_not_split_parameters(self):
        row = harvest.infoboxes('{{Infobox Monster|name=[[A|B]]|image={{thing|x=y}}|lifepoints=45,000}}')[0]
        self.assertEqual('[[A|B]]', row['name'])
        self.assertEqual('{{thing|x=y}}', row['image'])
        self.assertEqual(45000, harvest.integer(row['lifepoints']))
    def test_form_specific_values_preserve_unresolved_fields(self):
        out = harvest.harvest(self.response('{{Infobox Monster|lifepoints1=5,475|lifepoints2={{unknown}}|level=99}}'))
        self.assertEqual(2, len(out['forms']))
        self.assertEqual(5475, out['forms'][0]['numericCandidates']['lifePoints'])
        self.assertEqual(99, out['forms'][1]['numericCandidates']['level'])
        self.assertEqual('{{unknown}}', out['forms'][1]['requiresReview']['lifePoints'])
        self.assertIsNone(out['forms'][0]['requiresReview']['armour'])
    def test_unclosed_duplicate_or_missing_infobox_fails(self):
        for text in ['plain text', '{{Infobox Monster|name=x', '{{Infobox Monster|name=x|name=y}}']:
            with self.assertRaises(ValueError): harvest.infoboxes(text)
    def test_revisions_without_content_fail(self):
        with self.assertRaises(ValueError): harvest.harvest({'query':{'pages':[{'title':'Fixture','revisions':[{'revid':1}]}]}})
if __name__ == '__main__': unittest.main()
